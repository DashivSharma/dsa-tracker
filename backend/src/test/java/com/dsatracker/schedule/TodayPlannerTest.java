package com.dsatracker.schedule;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TodayPlannerTest {

    static final LocalDate WED = LocalDate.of(2026, 12, 16);
    final Schedule schedule = new Schedule(WED, ScheduleTest.BANK);

    private static List<String> keys(List<ScheduledDay> days) {
        return days.stream().map(ScheduledDay::itemKey).toList();
    }

    @Test
    void onDayOneWithNothingDone_focusIsQ1() {
        TodayPlan plan = TodayPlanner.plan(schedule, Set.of(), WED);
        assertThat(plan.focus().itemKey()).isEqualTo("Q1");
        assertThat(plan.overdue()).isEmpty();
        assertThat(plan.revisionDay()).isNull();
    }

    @Test
    void whenTodaysIsDone_focusStaysOnTodaysItemSoItShowsAsDone() {
        TodayPlan plan = TodayPlanner.plan(schedule, Set.of("Q1"), WED);
        assertThat(plan.focus().itemKey()).isEqualTo("Q1");
        assertThat(plan.overdue()).isEmpty();
    }

    @Test
    void missedDaysBecomeCatchUp_oldestFirst() {
        // Saturday 19 Dec, nothing done: Q1 to Q4 are all due.
        TodayPlan plan = TodayPlanner.plan(schedule, Set.of(), LocalDate.of(2026, 12, 19));
        assertThat(plan.focus().itemKey()).isEqualTo("Q1");
        assertThat(keys(plan.overdue())).containsExactly("Q2", "Q3", "Q4");
    }

    @Test
    void doingTheOldestFirstAdvancesTheFocus() {
        TodayPlan plan = TodayPlanner.plan(schedule, Set.of("Q1"), LocalDate.of(2026, 12, 18));
        assertThat(plan.focus().itemKey()).isEqualTo("Q2");
        assertThat(keys(plan.overdue())).containsExactly("Q3");
    }

    @Test
    void aGapInTheMiddleIsStillFound() {
        TodayPlan plan = TodayPlanner.plan(schedule, Set.of("Q1", "Q3", "Q4"), LocalDate.of(2026, 12, 19));
        assertThat(plan.focus().itemKey()).isEqualTo("Q2");
        assertThat(plan.overdue()).isEmpty();
    }

    @Test
    void aSundayWithNothingToCatchUp_hasNoFocusButShowsTheRevisionDay() {
        TodayPlan plan = TodayPlanner.plan(schedule, Set.of("Q1", "Q2", "Q3", "Q4"), LocalDate.of(2026, 12, 20));
        assertThat(plan.focus()).isNull();
        assertThat(plan.revisionDay().itemKey()).isEqualTo("R1");
        assertThat(plan.overdue()).isEmpty();
    }

    @Test
    void aSundayWithOverdueQuestions_stillCatchesUpAndShowsTheRevisionDay() {
        TodayPlan plan = TodayPlanner.plan(schedule, Set.of("Q1"), LocalDate.of(2026, 12, 20));
        assertThat(plan.focus().itemKey()).isEqualTo("Q2");
        assertThat(keys(plan.overdue())).containsExactly("Q3", "Q4");
        assertThat(plan.revisionDay().itemKey()).isEqualTo("R1");
    }

    @Test
    void missedRevisionDaysNeverPileUpAsCatchUp() {
        // Monday 21 Dec: Q1 to Q4 done, R1 (Sunday) skipped. Focus is Q5 and nothing is overdue.
        TodayPlan plan = TodayPlanner.plan(schedule, Set.of("Q1", "Q2", "Q3", "Q4"), LocalDate.of(2026, 12, 21));
        assertThat(plan.focus().itemKey()).isEqualTo("Q5");
        assertThat(plan.overdue()).isEmpty();
    }

    @Test
    void beforeTheStartDate_focusIsTheFirstQuestion() {
        TodayPlan plan = TodayPlanner.plan(schedule, Set.of(), WED.minusDays(10));
        assertThat(plan.focus().itemKey()).isEqualTo("Q1");
        assertThat(plan.overdue()).isEmpty();
    }

    @Test
    void beforeAStartOnASunday_focusSkipsTheRevisionSlot() {
        Schedule sundayStart = new Schedule(LocalDate.of(2026, 12, 20), ScheduleTest.BANK);
        assertThat(sundayStart.days().get(0).itemKey()).isEqualTo("R1");
        assertThat(TodayPlanner.plan(sundayStart, Set.of(), LocalDate.of(2026, 12, 1)).focus().itemKey()).isEqualTo("Q1");
    }

    @Test
    void afterThePlanEnds_unfinishedQuestionsAreStillOffered_andAllDoneMeansNoFocus() {
        LocalDate later = schedule.endDate().plusDays(30);
        assertThat(TodayPlanner.plan(schedule, Set.of(), later).focus().itemKey()).isEqualTo("Q1");

        Set<String> all = new java.util.HashSet<>();
        for (int i = 1; i <= schedule.days().stream().filter(ScheduledDay::isQuestion).count(); i++) all.add("Q" + i);
        TodayPlan done = TodayPlanner.plan(schedule, all, later);
        assertThat(done.focus()).isNull();
        assertThat(done.overdue()).isEmpty();
    }

    private static final LocalDate THU = WED.plusDays(1);

    @Test
    void doingThreeInOneDay_thatDayStillShowsTodaysAsDone_andOffersTheNextOnes() {
        Map<String, LocalDate> done = Map.of("Q1", WED, "Q2", WED, "Q3", WED);
        TodayPlan plan = TodayPlanner.plan(schedule, done, WED);
        assertThat(plan.focus().itemKey()).isEqualTo("Q1");
        assertThat(keys(plan.upNext())).containsExactly("Q4", "Q5", "Q6");
    }

    @Test
    void theNextDay_theFocusRollsForwardToTheFirstQuestionNotDoneYet() {
        Map<String, LocalDate> done = Map.of("Q1", WED, "Q2", WED, "Q3", WED);
        TodayPlan plan = TodayPlanner.plan(schedule, done, THU);
        assertThat(plan.focus().itemKey()).isEqualTo("Q4");
        assertThat(plan.overdue()).isEmpty();
        assertThat(keys(plan.upNext())).containsExactly("Q5", "Q6", "Q7");
    }

    @Test
    void afterFinishingTheRolledForwardQuestion_itStaysAsTheFocusShownDone() {
        Map<String, LocalDate> done = Map.of("Q1", WED, "Q2", WED, "Q3", WED, "Q4", THU);
        assertThat(TodayPlanner.plan(schedule, done, THU).focus().itemKey()).isEqualTo("Q4");
    }

    @Test
    void doneEarlyButNothingElseLeft_focusIsNull() {
        Map<String, LocalDate> done = new java.util.HashMap<>();
        for (int i = 1; i <= ScheduleTest.BANK.size(); i++) done.put("Q" + i, WED);
        assertThat(TodayPlanner.plan(schedule, done, THU).focus()).isNull();
    }
}
