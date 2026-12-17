package com.dsatracker.schedule;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

/** Streaks are runs of consecutive calendar days with at least one completion. */
public final class StreakCalculator {

    private StreakCalculator() {}

    /**
     * Length of the run that ends today. If nothing is done yet today, the run that ended yesterday still
     * counts, because the day is not over. Completions dated after today are ignored.
     */
    public static int current(Collection<LocalDate> completionDates, LocalDate today) {
        Set<LocalDate> days = new TreeSet<>(completionDates);
        LocalDate cursor = days.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (days.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    public static int longest(Collection<LocalDate> completionDates) {
        TreeSet<LocalDate> days = new TreeSet<>(completionDates);
        int best = 0;
        int run = 0;
        LocalDate prev = null;
        for (LocalDate d : days) {
            run = (prev != null && prev.plusDays(1).equals(d)) ? run + 1 : 1;
            best = Math.max(best, run);
            prev = d;
        }
        return best;
    }
}
