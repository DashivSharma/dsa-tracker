package com.dsatracker.schedule;

import static org.assertj.core.api.Assertions.assertThat;

import com.dsatracker.question.QuestionBank;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScheduleTest {

    static final QuestionBank BANK = new QuestionBank();
    static final LocalDate START = LocalDate.of(2026, 12, 16); // a Wednesday

    final Schedule schedule = new Schedule(START, BANK);

    @Test
    void defaultStartIsAWednesday() {
        assertThat(START.getDayOfWeek()).isEqualTo(DayOfWeek.WEDNESDAY);
    }

    @Test
    void runs365DaysEndingOn2027_12_15() {
        assertThat(schedule.days()).hasSize(365);
        assertThat(schedule.days().get(0).date()).isEqualTo(START);
        assertThat(schedule.endDate()).isEqualTo(LocalDate.of(2027, 12, 15));
    }

    @Test
    void every_sunday_is_a_revision_day_and_there_are_52() {
        List<ScheduledDay> sundays = schedule.days().stream().filter(d -> d.date().getDayOfWeek() == DayOfWeek.SUNDAY).toList();
        assertThat(sundays).hasSize(52).allMatch(d -> d.type() == DayType.REVISION);
        assertThat(schedule.days().stream().filter(d -> d.type() == DayType.REVISION)).hasSize(53);
    }

    @Test
    void the_other_days_hold_questions_1_to_312_in_order() {
        List<ScheduledDay> qs = schedule.days().stream().filter(ScheduledDay::isQuestion).toList();
        assertThat(qs).hasSize(312);
        for (int i = 0; i < qs.size(); i++) {
            assertThat(qs.get(i).itemKey()).isEqualTo("Q" + (i + 1));
            assertThat(qs.get(i).question().order()).isEqualTo(i + 1);
            assertThat(qs.get(i).date().getDayOfWeek()).isNotEqualTo(DayOfWeek.SUNDAY);
        }
    }

    @Test
    void firstWeekLayout() {
        assertThat(schedule.days().subList(0, 7)).extracting(ScheduledDay::itemKey)
                .containsExactly("Q1", "Q2", "Q3", "Q4", "R1", "Q5", "Q6");
        assertThat(schedule.days().get(4).date()).isEqualTo(LocalDate.of(2026, 12, 20));
    }

    @Test
    void revisionKeysRunR1ToR53() {
        List<String> keys = schedule.days().stream().filter(d -> !d.isQuestion()).map(ScheduledDay::itemKey).toList();
        assertThat(keys.get(0)).isEqualTo("R1");
        assertThat(keys.get(52)).isEqualTo("R53");
    }

    @Test
    void lookupByKeyAndDate() {
        assertThat(schedule.byItemKey("Q312").orElseThrow().date()).isEqualTo(LocalDate.of(2027, 12, 14));
        assertThat(schedule.byItemKey("Q313")).isEmpty();
        assertThat(schedule.byItemKey("R54")).isEmpty();
        assertThat(schedule.onDate(START).orElseThrow().itemKey()).isEqualTo("Q1");
        assertThat(schedule.onDate(START.minusDays(1))).isEmpty();
        assertThat(schedule.onDate(schedule.endDate().plusDays(1))).isEmpty();
    }

    @Test
    void anyStartWeekdayStillGives312QuestionsAnd53RevisionDays() {
        for (int offset = 0; offset < 7; offset++) {
            Schedule s = new Schedule(START.plusDays(offset), BANK);
            assertThat(s.days()).hasSize(365);
            assertThat(s.days().stream().filter(ScheduledDay::isQuestion)).as("start +%d", offset).hasSize(312);
            assertThat(s.days().stream().filter(d -> !d.isQuestion())).as("start +%d", offset).hasSize(53);
            assertThat(s.days().stream().filter(d -> d.date().getDayOfWeek() == DayOfWeek.SUNDAY))
                    .allMatch(d -> d.type() == DayType.REVISION);
            assertThat(s.byItemKey("Q312")).isPresent();
        }
    }

    @Test
    void statusRules() {
        ScheduledDay q1 = schedule.days().get(0);
        LocalDate day1 = q1.date();
        assertThat(Schedule.statusOf(q1, true, day1.plusDays(5))).isEqualTo(DayStatus.DONE);
        assertThat(Schedule.statusOf(q1, false, day1)).isEqualTo(DayStatus.TODAY);
        assertThat(Schedule.statusOf(q1, false, day1.plusDays(1))).isEqualTo(DayStatus.OVERDUE);
        assertThat(Schedule.statusOf(q1, false, day1.minusDays(1))).isEqualTo(DayStatus.UPCOMING);
    }
}
