package com.dsatracker.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class Dtos {
    private Dtos() {}

    // ---- requests ----
    public record RegisterRequest(
            @NotBlank(message = "Enter your name") @Size(max = 100, message = "Name must be 100 characters or fewer") String name,
            @NotBlank(message = "Enter your email") @Email(message = "Enter a valid email address") @Size(max = 200) String email,
            @NotBlank(message = "Enter a password") @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters") String password,
            LocalDate startDate) {}

    public record LoginRequest(
            @NotBlank(message = "Enter your email") String email,
            @NotBlank(message = "Enter your password") String password) {}

    public record UpdateMeRequest(
            @NotBlank(message = "Enter your name") @Size(max = 100, message = "Name must be 100 characters or fewer") String name,
            @NotNull(message = "Pick a start date") LocalDate startDate) {}

    /** Null fields mean "leave unchanged". Send notes "" to clear notes and timeMinutes 0 to clear the time. */
    public record ProgressRequest(
            Boolean done,
            LocalDate completedOn,
            @Size(max = 20000, message = "Notes must be 20,000 characters or fewer") String notes,
            @Min(value = 0, message = "Time can't be negative") @Max(value = 1440, message = "Time must be under 24 hours") Integer timeMinutes,
            Boolean needsRevision) {}

    // ---- responses ----
    public record UserDto(Long id, String email, String name, LocalDate startDate) {}

    public record AuthResponse(String token, UserDto user) {}

    public record QuestionDto(int order, String title, String slug, String difficulty, String topic, String phase, int phaseNumber, String url) {}

    public record ProgressDto(boolean done, LocalDate completedOn, String notes, Integer timeMinutes, boolean needsRevision) {}

    public record DayDto(int dayNumber, LocalDate date, String type, String itemKey, QuestionDto question, ProgressDto progress, String status) {}

    public record Streaks(int current, int longest) {}

    public record Count(String name, int done, int total) {}

    public record PhaseCount(int phaseNumber, String name, int done, int total) {}

    public record TodayResponse(
            LocalDate today, LocalDate startDate, LocalDate endDate,
            DayDto focus, List<DayDto> overdue, List<DayDto> upNext,
            DayDto revisionDay, List<DayDto> revisionItems,
            Streaks streak, int questionsDone, int questionsTotal) {}

    public record StatsResponse(
            int totalDone, int totalQuestions, int revisionsDone, int revisionDaysTotal,
            List<PhaseCount> byPhase, List<Count> byTopic, List<Count> byDifficulty,
            int currentStreak, int longestStreak,
            Map<LocalDate, Integer> heatmap, List<DayDto> needsRevision) {}
}
