package com.financas.goal;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record GoalResponse(
        Long id,
        String title,
        String description,
        GoalType type,
        GoalPriority priority,
        long targetAmountCents,
        long currentAmountCents,
        long remainingAmountCents,
        int progressPercent,
        boolean completed,
        Long linkedAccountId,
        String linkedAccountName,
        LocalDate targetDate,
        boolean archived,
        List<GoalItemResponse> items,
        OffsetDateTime createdAt
) {
}
