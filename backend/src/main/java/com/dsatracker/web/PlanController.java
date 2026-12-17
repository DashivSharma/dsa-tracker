package com.dsatracker.web;

import com.dsatracker.progress.ProgressService;
import com.dsatracker.schedule.PlanService;
import com.dsatracker.web.Dtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Plan", description = "Roadmap, today's focus, stats and progress. Dates are the client's local date as YYYY-MM-DD.")
@RestController
@RequestMapping("/api")
public class PlanController {

    private final CurrentUser current;
    private final PlanService plan;
    private final ProgressService progress;

    public PlanController(CurrentUser current, PlanService plan, ProgressService progress) {
        this.current = current;
        this.plan = plan;
        this.progress = progress;
    }

    @Operation(summary = "All 180 days with status and progress")
    @GetMapping("/roadmap")
    public List<DayDto> roadmap(@AuthenticationPrincipal Long userId,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return plan.roadmap(current.load(userId), today);
    }

    @Operation(summary = "Today's focus question, catch-up queue, and revision list on Sundays")
    @GetMapping("/today")
    public TodayResponse today(@AuthenticationPrincipal Long userId,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return plan.today(current.load(userId), today);
    }

    @Operation(summary = "Totals, per-phase/topic/difficulty counts, streaks, heatmap, revision flags")
    @GetMapping("/stats")
    public StatsResponse stats(@AuthenticationPrincipal Long userId,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return plan.stats(current.load(userId), today);
    }

    /** {@code today} is optional here: it only decides the status shown in the returned item. */
    @Operation(summary = "Create or update progress for Q12 or R3. Null fields are left unchanged.")
    @PutMapping("/progress/{itemKey}")
    public DayDto upsert(@AuthenticationPrincipal Long userId, @PathVariable String itemKey,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today,
                         @Valid @RequestBody ProgressRequest req) {
        return progress.upsert(current.load(userId), itemKey.toUpperCase(java.util.Locale.ROOT), req, today);
    }

    @Operation(summary = "Liveness check (no token needed)")
    @SecurityRequirements
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }
}
