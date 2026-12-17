package com.dsatracker.schedule;

import java.util.List;

/**
 * Result of the "what should I do today" rule.
 *
 * @param focus   oldest incomplete question dated on or before today; otherwise today's question (even if done);
 *                before the start date, the first question; null on a revision day with nothing to catch up, or after the plan ends
 * @param overdue the rest of the catch-up queue: other incomplete questions dated on or before today, oldest first (excludes {@code focus})
 * @param revisionDay today's slot when it is a revision day, else null
 */
public record TodayPlan(ScheduledDay focus, List<ScheduledDay> overdue, ScheduledDay revisionDay) {}
