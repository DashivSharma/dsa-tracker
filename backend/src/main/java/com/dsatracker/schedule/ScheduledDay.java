package com.dsatracker.schedule;

import com.dsatracker.question.Question;
import java.time.LocalDate;

/**
 * One slot in the 180-day plan. {@code question} is set only for question days.
 * {@code itemKey} is {@code Q<n>} for question n, or {@code R<k>} for the k-th revision day.
 */
public record ScheduledDay(int dayNumber, LocalDate date, DayType type, String itemKey, Question question) {

    public boolean isQuestion() {
        return type == DayType.QUESTION;
    }
}
