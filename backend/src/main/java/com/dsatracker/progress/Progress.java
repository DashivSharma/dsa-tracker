package com.dsatracker.progress;

import com.dsatracker.user.User;
import jakarta.persistence.*;
import java.time.LocalDate;

/** A row with {@code completedOn} set means the item is done. A row without it holds only notes or flags. */
@Entity
@Table(name = "progress", uniqueConstraints = @UniqueConstraint(name = "uk_progress_user_item", columnNames = {"user_id", "item_key"}))
public class Progress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "item_key", nullable = false, length = 16)
    private String itemKey;

    private LocalDate completedOn;

    @Column(columnDefinition = "text")
    private String notes;

    private Integer timeMinutes;

    @Column(nullable = false)
    private boolean needsRevision;

    protected Progress() {}

    public Progress(User user, String itemKey) {
        this.user = user;
        this.itemKey = itemKey;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getItemKey() { return itemKey; }
    public LocalDate getCompletedOn() { return completedOn; }
    public void setCompletedOn(LocalDate completedOn) { this.completedOn = completedOn; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Integer getTimeMinutes() { return timeMinutes; }
    public void setTimeMinutes(Integer timeMinutes) { this.timeMinutes = timeMinutes; }
    public boolean isNeedsRevision() { return needsRevision; }
    public void setNeedsRevision(boolean needsRevision) { this.needsRevision = needsRevision; }
    public boolean isDone() { return completedOn != null; }
}
