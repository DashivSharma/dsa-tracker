package com.dsatracker.progress;

import com.dsatracker.schedule.PlanService;
import com.dsatracker.schedule.Schedule;
import com.dsatracker.user.User;
import com.dsatracker.web.ApiException;
import com.dsatracker.web.Dtos.DayDto;
import com.dsatracker.web.Dtos.ProgressRequest;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProgressService {

    private final ProgressRepository repo;
    private final PlanService plan;

    public ProgressService(ProgressRepository repo, PlanService plan) {
        this.repo = repo;
        this.plan = plan;
    }

    @Transactional
    public DayDto upsert(User user, String itemKey, ProgressRequest req, LocalDate today) {
        Schedule schedule = plan.scheduleFor(user);
        var day = schedule.byItemKey(itemKey).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                "No item '" + itemKey + "' in your plan. Keys look like Q12 (question) or R3 (revision day)."));

        Progress p = repo.findByUserIdAndItemKey(user.getId(), itemKey).orElseGet(() -> new Progress(user, itemKey));

        if (req.done() != null) {
            if (req.done()) {
                if (req.completedOn() == null) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "completedOn is required when done is true. Send your local date as YYYY-MM-DD.");
                }
                p.setCompletedOn(req.completedOn());
            } else {
                p.setCompletedOn(null);
            }
        }
        if (req.notes() != null) p.setNotes(req.notes());
        if (req.timeMinutes() != null) p.setTimeMinutes(req.timeMinutes() == 0 ? null : req.timeMinutes());
        if (req.needsRevision() != null) p.setNeedsRevision(req.needsRevision());

        repo.save(p);
        return plan.toDto(day, p, today != null ? today : LocalDate.now());
    }
}
