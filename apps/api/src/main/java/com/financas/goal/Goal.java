package com.financas.goal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "goals")
public class Goal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GoalType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GoalPriority priority = GoalPriority.ESSENTIAL;

    @Column(name = "target_amount_cents", nullable = false)
    private long targetAmountCents;

    @Column(name = "current_amount_cents", nullable = false)
    private long currentAmountCents;

    @Column(name = "linked_account_id")
    private Long linkedAccountId;

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Column(name = "archived_at")
    private OffsetDateTime archivedAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected Goal() {
    }

    public Goal(
            Long userId,
            String title,
            String description,
            GoalType type,
            GoalPriority priority,
            long targetAmountCents,
            long currentAmountCents,
            Long linkedAccountId,
            LocalDate targetDate,
            OffsetDateTime createdAt) {
        this.userId = userId;
        this.title = title;
        this.description = description;
        this.type = type;
        this.priority = priority != null ? priority : GoalPriority.ESSENTIAL;
        this.targetAmountCents = targetAmountCents;
        this.currentAmountCents = currentAmountCents;
        this.linkedAccountId = linkedAccountId;
        this.targetDate = targetDate;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public GoalType getType() {
        return type;
    }

    public GoalPriority getPriority() {
        return priority;
    }

    public void setPriority(GoalPriority priority) {
        this.priority = priority != null ? priority : GoalPriority.ESSENTIAL;
    }

    public long getTargetAmountCents() {
        return targetAmountCents;
    }

    public void setTargetAmountCents(long targetAmountCents) {
        this.targetAmountCents = targetAmountCents;
    }

    public long getCurrentAmountCents() {
        return currentAmountCents;
    }

    public void setCurrentAmountCents(long currentAmountCents) {
        this.currentAmountCents = currentAmountCents;
    }

    public Long getLinkedAccountId() {
        return linkedAccountId;
    }

    public void setLinkedAccountId(Long linkedAccountId) {
        this.linkedAccountId = linkedAccountId;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public void setTargetDate(LocalDate targetDate) {
        this.targetDate = targetDate;
    }

    public OffsetDateTime getArchivedAt() {
        return archivedAt;
    }

    public void setArchivedAt(OffsetDateTime archivedAt) {
        this.archivedAt = archivedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
