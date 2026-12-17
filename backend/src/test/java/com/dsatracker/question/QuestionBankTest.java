package com.dsatracker.question;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class QuestionBankTest {

    private final QuestionBank bank = new QuestionBank();

    @Test
    void hasExactly312Rows() {
        assertThat(bank.size()).isEqualTo(312);
    }

    @Test
    void slugsAreUniqueAndWellFormed() {
        Set<String> seen = new HashSet<>();
        Pattern ok = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");
        for (Question q : bank.all()) {
            assertThat(q.slug()).as("slug of #%d %s", q.order(), q.title()).matches(ok);
            assertThat(seen.add(q.slug())).as("duplicate slug %s", q.slug()).isTrue();
        }
    }

    @Test
    void ordersRunFrom1To312() {
        for (int i = 0; i < bank.size(); i++) {
            assertThat(bank.all().get(i).order()).isEqualTo(i + 1);
        }
    }

    @Test
    void titlesAreUniqueAndEveryFieldIsFilled() {
        Set<String> titles = new HashSet<>();
        for (Question q : bank.all()) {
            assertThat(titles.add(q.title())).as("duplicate title %s", q.title()).isTrue();
            assertThat(q.difficulty()).isIn("Easy", "Medium", "Hard");
            assertThat(q.topic()).isNotBlank();
            assertThat(q.phase()).isNotBlank();
        }
    }

    @Test
    void phaseSizesMatchThePlan() {
        List<Integer> sizes = new java.util.ArrayList<>();
        for (int p = 1; p <= 17; p++) {
            int n = p;
            sizes.add((int) bank.all().stream().filter(q -> q.phaseNumber() == n).count());
        }
        assertThat(sizes).containsExactly(20, 10, 13, 13, 19, 11, 15, 18, 14, 12, 19, 33, 5, 41, 46, 15, 8);
        assertThat(bank.all().stream().mapToInt(Question::phaseNumber).max().getAsInt()).isEqualTo(17);
    }

    @Test
    void everyQuestionHasAnHttpsUrl_andFirstOnesAreLeetCode() {
        for (Question q : bank.all()) {
            assertThat(q.url()).as("url of #%d", q.order()).startsWith("https://");
        }
        assertThat(bank.get(1).title()).isEqualTo("Two Sum");
        assertThat(bank.get(1).url()).isEqualTo("https://leetcode.com/problems/two-sum/");
    }

    @Test
    void csesProblemsLinkToCses() {
        Question cses = bank.all().stream().filter(q -> q.slug().startsWith("cses-")).findFirst().orElseThrow();
        assertThat(cses.url()).isEqualTo("https://cses.fi/problemset/task/" + cses.slug().substring(5));
    }

    @Test
    void withinEachPhase_difficultyNeverGoesBackwards() {
        List<String> rank = List.of("Easy", "Medium", "Hard");
        for (int i = 1; i < bank.size(); i++) {
            Question a = bank.get(i), b = bank.get(i + 1);
            if (a.phaseNumber() == b.phaseNumber()) {
                assertThat(rank.indexOf(b.difficulty())).as("#%d after #%d", b.order(), a.order()).isGreaterThanOrEqualTo(rank.indexOf(a.difficulty()));
            }
        }
    }

    @Test
    void quotedCommasSurviveParsing() {
        assertThat(QuestionBank.parseLine("61,\"Pow(x, n)\",powx-n,Medium,Recursion,\"Recursion, trees, BST\",https://leetcode.com/problems/powx-n/"))
                .containsExactly("61", "Pow(x, n)", "powx-n", "Medium", "Recursion", "Recursion, trees, BST", "https://leetcode.com/problems/powx-n/");
    }
}
