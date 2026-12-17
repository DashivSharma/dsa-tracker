package com.dsatracker.schedule;

import static org.assertj.core.api.Assertions.assertThat;

import com.dsatracker.progress.Progress;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RevisionCandidatesTest {

    final Schedule schedule = new Schedule(LocalDate.of(2026, 12, 16), ScheduleTest.BANK);
    final PlanService service = new PlanService(ScheduleTest.BANK, null);

    private static Progress done(String key, LocalDate on, boolean flag) {
        Progress p = new Progress(null, key);
        p.setCompletedOn(on);
        p.setNeedsRevision(flag);
        return p;
    }

    @Test
    void flaggedComeFirst_thenThisWeeksFinished_andOldUnflaggedAreLeftOut() {
        LocalDate sunday = LocalDate.of(2027, 1, 3);
        Map<String, Progress> progress = new HashMap<>();
        progress.put("Q1", done("Q1", LocalDate.of(2026, 12, 16), false)); // 18 days ago, not flagged
        progress.put("Q2", done("Q2", LocalDate.of(2026, 12, 17), true)); // old but flagged
        progress.put("Q12", done("Q12", LocalDate.of(2026, 12, 30), false)); // within 7 days
        progress.put("Q13", done("Q13", LocalDate.of(2027, 1, 2), false)); // newest
        Progress notDone = new Progress(null, "Q14");
        notDone.setNeedsRevision(true); // flagged but never finished still shows
        progress.put("Q14", notDone);

        var keys = service.revisionCandidates(schedule, progress, sunday).stream().map(ScheduledDay::itemKey).toList();
        assertThat(keys).containsExactly("Q2", "Q14", "Q13", "Q12");
    }
}
