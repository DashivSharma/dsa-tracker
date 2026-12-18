package com.dsatracker.schedule;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TodayPlanner {

    public static final int UP_NEXT = 3;

    private TodayPlanner() {}

    /** Same as the map version, treating every done item as finished today (no roll-forward). */
    public static TodayPlan plan(Schedule schedule, Set<String> doneKeys, LocalDate today) {
        Map<String, LocalDate> completedOn = new HashMap<>();
        doneKeys.forEach(k -> completedOn.put(k, today));
        return plan(schedule, completedOn, today);
    }

    /**
     * @param completedOn item key to the date it was finished; absent means not done
     * @param today       the client's local date
     */
    public static TodayPlan plan(Schedule schedule, Map<String, LocalDate> completedOn, LocalDate today) {
        List<ScheduledDay> incomplete = new ArrayList<>();
        List<ScheduledDay> unfinished = new ArrayList<>();
        for (ScheduledDay d : schedule.days()) {
            if (!d.isQuestion() || completedOn.containsKey(d.itemKey())) continue;
            unfinished.add(d);
            if (!d.date().isAfter(today)) incomplete.add(d);
        }
        ScheduledDay todaySlot = schedule.onDate(today).orElse(null);
        ScheduledDay revisionDay = todaySlot != null && !todaySlot.isQuestion() ? todaySlot : null;

        ScheduledDay focus;
        List<ScheduledDay> overdue;
        if (!incomplete.isEmpty()) {
            focus = incomplete.get(0);
            overdue = List.copyOf(incomplete.subList(1, incomplete.size()));
        } else {
            overdue = List.of();
            if (today.isBefore(schedule.startDate())) {
                focus = schedule.days().stream().filter(ScheduledDay::isQuestion).findFirst().orElse(null);
            } else if (todaySlot != null && todaySlot.isQuestion()) {
                focus = todaySlot;
                if (!today.equals(completedOn.get(todaySlot.itemKey()))) {
                    // Today's question was finished on an earlier day. Roll forward, unless something was already finished today.
                    ScheduledDay doneToday = null;
                    for (ScheduledDay d : schedule.days()) {
                        if (d.isQuestion() && today.equals(completedOn.get(d.itemKey()))) doneToday = d;
                    }
                    focus = doneToday != null ? doneToday : (unfinished.isEmpty() ? null : unfinished.get(0));
                }
            } else {
                focus = null;
            }
        }
        final ScheduledDay f = focus;
        List<ScheduledDay> upNext = unfinished.stream()
                .filter(d -> d.date().isAfter(today) && !d.equals(f))
                .limit(UP_NEXT).toList();
        return new TodayPlan(focus, overdue, revisionDay, upNext);
    }
}
