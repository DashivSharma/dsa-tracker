package com.dsatracker.schedule;

import com.dsatracker.progress.Progress;
import com.dsatracker.progress.ProgressRepository;
import com.dsatracker.question.Question;
import com.dsatracker.question.QuestionBank;
import com.dsatracker.user.User;
import com.dsatracker.web.Dtos.*;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Joins a user's schedule with their progress rows to answer roadmap, today and stats requests. */
@Service
@Transactional(readOnly = true)
public class PlanService {

    private static final ProgressDto EMPTY = new ProgressDto(false, null, "", null, false);
    private static final int REVISION_LOOKBACK_DAYS = 7;

    private final QuestionBank bank;
    private final ProgressRepository progressRepo;

    public PlanService(QuestionBank bank, ProgressRepository progressRepo) {
        this.bank = bank;
        this.progressRepo = progressRepo;
    }

    public Schedule scheduleFor(User user) {
        return new Schedule(user.getStartDate(), bank);
    }

    public List<DayDto> roadmap(User user, LocalDate today) {
        Schedule schedule = scheduleFor(user);
        Map<String, Progress> progress = progressByKey(user);
        return schedule.days().stream().map(d -> toDto(d, progress.get(d.itemKey()), today)).toList();
    }

    public TodayResponse today(User user, LocalDate today) {
        Schedule schedule = scheduleFor(user);
        Map<String, Progress> progress = progressByKey(user);
        Set<String> done = doneKeys(progress);
        TodayPlan plan = TodayPlanner.plan(schedule, completedOnByKey(progress), today);

        List<DayDto> revisionItems = List.of();
        if (plan.revisionDay() != null) {
            revisionItems = revisionCandidates(schedule, progress, today).stream()
                    .map(d -> toDto(d, progress.get(d.itemKey()), today)).toList();
        }
        int questionsDone = (int) schedule.days().stream().filter(d -> d.isQuestion() && done.contains(d.itemKey())).count();
        return new TodayResponse(
                today, schedule.startDate(), schedule.endDate(),
                plan.focus() == null ? null : toDto(plan.focus(), progress.get(plan.focus().itemKey()), today),
                plan.overdue().stream().map(d -> toDto(d, progress.get(d.itemKey()), today)).toList(),
                plan.upNext().stream().map(d -> toDto(d, progress.get(d.itemKey()), today)).toList(),
                plan.revisionDay() == null ? null : toDto(plan.revisionDay(), progress.get(plan.revisionDay().itemKey()), today),
                revisionItems,
                new Streaks(StreakCalculator.current(completionDates(progress), today), StreakCalculator.longest(completionDates(progress))),
                questionsDone, bank.size());
    }

    public StatsResponse stats(User user, LocalDate today) {
        Schedule schedule = scheduleFor(user);
        Map<String, Progress> progress = progressByKey(user);
        Set<String> done = doneKeys(progress);

        Map<Integer, int[]> phase = new TreeMap<>();
        Map<Integer, String> phaseNames = new HashMap<>();
        Map<String, int[]> topic = new LinkedHashMap<>();
        Map<String, int[]> difficulty = new LinkedHashMap<>();
        for (String d : List.of("Easy", "Medium", "Hard")) difficulty.put(d, new int[2]);

        int totalDone = 0;
        for (Question q : bank.all()) {
            boolean isDone = done.contains("Q" + q.order());
            tally(phase.computeIfAbsent(q.phaseNumber(), k -> new int[2]), isDone);
            phaseNames.put(q.phaseNumber(), q.phase());
            tally(topic.computeIfAbsent(q.topic(), k -> new int[2]), isDone);
            tally(difficulty.computeIfAbsent(q.difficulty(), k -> new int[2]), isDone);
            if (isDone) totalDone++;
        }
        int revisionDaysTotal = (int) schedule.days().stream().filter(d -> !d.isQuestion()).count();
        int revisionsDone = (int) schedule.days().stream().filter(d -> !d.isQuestion() && done.contains(d.itemKey())).count();

        Map<LocalDate, Integer> heatmap = new TreeMap<>();
        List<LocalDate> dates = progress.values().stream().filter(Progress::isDone).map(Progress::getCompletedOn).toList();
        for (LocalDate date : dates) heatmap.merge(date, 1, Integer::sum);

        List<DayDto> flagged = schedule.days().stream()
                .filter(d -> d.isQuestion() && progress.get(d.itemKey()) != null && progress.get(d.itemKey()).isNeedsRevision())
                .map(d -> toDto(d, progress.get(d.itemKey()), today)).toList();

        return new StatsResponse(
                totalDone, bank.size(), revisionsDone, revisionDaysTotal,
                phase.entrySet().stream().map(e -> new PhaseCount(e.getKey(), phaseNames.get(e.getKey()), e.getValue()[0], e.getValue()[1])).toList(),
                topic.entrySet().stream().map(e -> new Count(e.getKey(), e.getValue()[0], e.getValue()[1])).toList(),
                difficulty.entrySet().stream().map(e -> new Count(e.getKey(), e.getValue()[0], e.getValue()[1])).toList(),
                StreakCalculator.current(dates, today), StreakCalculator.longest(dates),
                heatmap, flagged);
    }

    /** Questions flagged "needs revision", plus any question finished in the last 7 days. Flagged first, then newest. */
    List<ScheduledDay> revisionCandidates(Schedule schedule, Map<String, Progress> progress, LocalDate today) {
        LocalDate since = today.minusDays(REVISION_LOOKBACK_DAYS);
        List<ScheduledDay> out = new ArrayList<>();
        for (ScheduledDay d : schedule.days()) {
            if (!d.isQuestion()) continue;
            Progress p = progress.get(d.itemKey());
            if (p == null) continue;
            boolean recent = p.isDone() && !p.getCompletedOn().isBefore(since) && !p.getCompletedOn().isAfter(today);
            if (p.isNeedsRevision() || recent) out.add(d);
        }
        out.sort(Comparator
                .comparing((ScheduledDay d) -> !progress.get(d.itemKey()).isNeedsRevision())
                .thenComparing(d -> progress.get(d.itemKey()).getCompletedOn(), Comparator.nullsLast(Comparator.reverseOrder())));
        return out;
    }

    public DayDto toDto(ScheduledDay d, Progress p, LocalDate today) {
        ProgressDto pd = p == null ? EMPTY : new ProgressDto(p.isDone(), p.getCompletedOn(),
                p.getNotes() == null ? "" : p.getNotes(), p.getTimeMinutes(), p.isNeedsRevision());
        Question q = d.question();
        QuestionDto qd = q == null ? null
                : new QuestionDto(q.order(), q.title(), q.slug(), q.difficulty(), q.topic(), q.phase(), q.phaseNumber(), q.url());
        return new DayDto(d.dayNumber(), d.date(), d.type().name().toLowerCase(Locale.ROOT), d.itemKey(), qd, pd,
                Schedule.statusOf(d, pd.done(), today).name().toLowerCase(Locale.ROOT));
    }

    private Map<String, Progress> progressByKey(User user) {
        return progressRepo.findByUserId(user.getId()).stream()
                .collect(Collectors.toMap(Progress::getItemKey, p -> p, (a, b) -> a));
    }

    private static Set<String> doneKeys(Map<String, Progress> progress) {
        return progress.values().stream().filter(Progress::isDone).map(Progress::getItemKey).collect(Collectors.toSet());
    }

    private static Map<String, LocalDate> completedOnByKey(Map<String, Progress> progress) {
        return progress.values().stream().filter(Progress::isDone)
                .collect(Collectors.toMap(Progress::getItemKey, Progress::getCompletedOn));
    }

    private static List<LocalDate> completionDates(Map<String, Progress> progress) {
        return progress.values().stream().filter(Progress::isDone).map(Progress::getCompletedOn).toList();
    }

    private static void tally(int[] counts, boolean done) {
        if (done) counts[0]++;
        counts[1]++;
    }
}
