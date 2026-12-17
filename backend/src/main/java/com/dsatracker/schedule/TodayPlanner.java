package com.dsatracker.schedule;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class TodayPlanner {

    private TodayPlanner() {}

    /**
     * @param doneKeys item keys that are completed
     * @param today    the client's local date
     */
    public static TodayPlan plan(Schedule schedule, Set<String> doneKeys, LocalDate today) {
        List<ScheduledDay> incomplete = new ArrayList<>();
        for (ScheduledDay d : schedule.days()) {
            if (d.isQuestion() && !d.date().isAfter(today) && !doneKeys.contains(d.itemKey())) {
                incomplete.add(d);
            }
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
            } else {
                focus = null;
            }
        }
        return new TodayPlan(focus, overdue, revisionDay);
    }
}
