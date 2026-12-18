package com.dsatracker.schedule;

import java.util.List;

/**
 * Result of the "what should I do today" rule.
 *
 * @param focus   oldest incomplete question dated on or before today. If everything due is done and today's question
 *                was finished early, the next unfinished question (the plan rolls forward). If today's question was
 *                finished today, it stays as the focus so the page can show it done. Before the start date, the first
 *                question. Null on a revision day with nothing to catch up, when all questions are done, or after the plan ends.
 * @param overdue the rest of the catch-up queue: other incomplete questions dated on or before today, oldest first (excludes {@code focus})
 * @param revisionDay today's slot when it is a revision day, else null
 * @param upNext  the next few unfinished questions after the focus, for working ahead
 */
public record TodayPlan(ScheduledDay focus, List<ScheduledDay> overdue, ScheduledDay revisionDay, List<ScheduledDay> upNext) {}
