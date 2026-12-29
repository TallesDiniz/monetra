package com.financas.goal;

import java.time.OffsetDateTime;

public record GoalItemResponse(
        Long id,
        String title,
        long estimatedCostCents,
        boolean purchased,
        OffsetDateTime purchasedAt,
        int displayOrder
) {
    public static GoalItemResponse from(GoalItem item) {
        return new GoalItemResponse(
                item.getId(),
                item.getTitle(),
                item.getEstimatedCostCents(),
                item.isPurchased(),
                item.getPurchasedAt(),
                item.getDisplayOrder()
        );
    }
}
