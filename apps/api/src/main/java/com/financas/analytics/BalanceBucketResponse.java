package com.financas.analytics;

public record BalanceBucketResponse(
        String label,
        long incomeCents,
        long expenseCents
) {
}
