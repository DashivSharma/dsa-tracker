package com.dsatracker.question;

/**
 * One row of questions.csv. {@code order} is 1-based and matches the item key {@code Q<order>}.
 * {@code url} is where the problem is solved: LeetCode for free problems, CSES (or another free site)
 * otherwise. It is stored per row so a premium problem can point at a free alternative.
 */
public record Question(int order, String title, String slug, String difficulty, String topic, String phase, int phaseNumber, String url) {
}
