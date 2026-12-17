package com.dsatracker.schedule;

import com.dsatracker.question.QuestionBank;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Builds the 365-day plan for a start date. Pure logic, no Spring, no database.
 *
 * <ul>
 *   <li>Every Sunday is a revision day.</li>
 *   <li>Other days take the questions in order. If the start date leaves more non-Sundays than questions
 *       (365 days hold 52 or 53 Sundays, the bank has 312 questions), the leftover days become extra revision days.</li>
 * </ul>
 */
public final class Schedule {

    public static final int TOTAL_DAYS = 365;

    private final LocalDate startDate;
    private final List<ScheduledDay> days;
    private final Map<String, ScheduledDay> byKey = new HashMap<>();

    public Schedule(LocalDate startDate, QuestionBank bank) {
        this.startDate = startDate;
        List<ScheduledDay> built = new ArrayList<>(TOTAL_DAYS);
        int nextQuestion = 1;
        int nextRevision = 1;
        for (int i = 0; i < TOTAL_DAYS; i++) {
            LocalDate date = startDate.plusDays(i);
            boolean sunday = date.getDayOfWeek() == DayOfWeek.SUNDAY;
            ScheduledDay day;
            if (!sunday && nextQuestion <= bank.size()) {
                day = new ScheduledDay(i + 1, date, DayType.QUESTION, "Q" + nextQuestion, bank.get(nextQuestion));
                nextQuestion++;
            } else {
                day = new ScheduledDay(i + 1, date, DayType.REVISION, "R" + nextRevision, null);
                nextRevision++;
            }
            built.add(day);
            byKey.put(day.itemKey(), day);
        }
        this.days = List.copyOf(built);
    }

    public LocalDate startDate() {
        return startDate;
    }

    public LocalDate endDate() {
        return days.get(days.size() - 1).date();
    }

    public List<ScheduledDay> days() {
        return days;
    }

    public Optional<ScheduledDay> byItemKey(String itemKey) {
        return Optional.ofNullable(byKey.get(itemKey));
    }

    public Optional<ScheduledDay> onDate(LocalDate date) {
        long offset = java.time.temporal.ChronoUnit.DAYS.between(startDate, date);
        return offset >= 0 && offset < days.size() ? Optional.of(days.get((int) offset)) : Optional.empty();
    }

    /** Status of a day given whether it is done. Revision days that were missed show as overdue but never pile up as catch-up. */
    public static DayStatus statusOf(ScheduledDay day, boolean done, LocalDate today) {
        if (done) return DayStatus.DONE;
        if (day.date().isEqual(today)) return DayStatus.TODAY;
        return day.date().isBefore(today) ? DayStatus.OVERDUE : DayStatus.UPCOMING;
    }
}
