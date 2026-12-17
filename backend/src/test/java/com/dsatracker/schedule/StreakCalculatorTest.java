package com.dsatracker.schedule;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class StreakCalculatorTest {

    static final LocalDate D = LocalDate.of(2026, 12, 16);

    private static List<LocalDate> days(int... offsets) {
        return java.util.Arrays.stream(offsets).mapToObj(D::plusDays).toList();
    }

    @Test
    void noCompletionsMeansZero() {
        assertThat(StreakCalculator.current(List.of(), D)).isZero();
        assertThat(StreakCalculator.longest(List.of())).isZero();
    }

    @Test
    void runEndingTodayCounts() {
        assertThat(StreakCalculator.current(days(0, 1, 2), D.plusDays(2))).isEqualTo(3);
    }

    @Test
    void runEndingYesterdayStillCountsBecauseTodayIsNotOver() {
        assertThat(StreakCalculator.current(days(0, 1, 2), D.plusDays(3))).isEqualTo(3);
    }

    @Test
    void aMissedFullDayBreaksTheCurrentStreak() {
        assertThat(StreakCalculator.current(days(0, 1, 2), D.plusDays(4))).isZero();
    }

    @Test
    void duplicatesOnOneDayCountOnce() {
        assertThat(StreakCalculator.current(days(0, 0, 0, 1), D.plusDays(1))).isEqualTo(2);
        assertThat(StreakCalculator.longest(days(0, 0, 0, 1))).isEqualTo(2);
    }

    @Test
    void futureDatesAreIgnoredForTheCurrentStreak() {
        assertThat(StreakCalculator.current(days(0, 1, 5, 6, 7), D.plusDays(1))).isEqualTo(2);
    }

    @Test
    void longestFindsTheBestRunEvenWhenItIsInThePast() {
        List<LocalDate> d = days(0, 1, 2, 3, 4, 10, 11, 20);
        assertThat(StreakCalculator.longest(d)).isEqualTo(5);
        assertThat(StreakCalculator.current(d, D.plusDays(20))).isEqualTo(1);
    }

    @Test
    void streakCrossesMonthAndYearBoundaries() {
        List<LocalDate> d = List.of(LocalDate.of(2026, 12, 30), LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1));
        assertThat(StreakCalculator.longest(d)).isEqualTo(3);
        assertThat(StreakCalculator.current(d, LocalDate.of(2027, 1, 1))).isEqualTo(3);
    }
}
