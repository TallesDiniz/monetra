package com.financas.goal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "goal_items")
public class GoalItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "goal_id", nullable = false)
    private Long goalId;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(name = "estimated_cost_cents", nullable = false)
    private long estimatedCostCents;

    @Column(nullable = false)
    private boolean purchased;

    @Column(name = "purchased_at")
    private OffsetDateTime purchasedAt;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected GoalItem() {
    }

    public GoalItem(Long goalId, String title, long estimatedCostCents, int displayOrder) {
        this.goalId = goalId;
        this.title = title;
        this.estimatedCostCents = estimatedCostCents;
        this.purchased = false;
        this.displayOrder = displayOrder;
    }

    public Long getId() {
        return id;
    }

    public Long getGoalId() {
        return goalId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public long getEstimatedCostCents() {
        return estimatedCostCents;
    }

    public void setEstimatedCostCents(long estimatedCostCents) {
        this.estimatedCostCents = estimatedCostCents;
    }

    public boolean isPurchased() {
        return purchased;
    }

    public void setPurchased(boolean purchased) {
        this.purchased = purchased;
    }

    public OffsetDateTime getPurchasedAt() {
        return purchasedAt;
    }

    public void setPurchasedAt(OffsetDateTime purchasedAt) {
        this.purchasedAt = purchasedAt;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
