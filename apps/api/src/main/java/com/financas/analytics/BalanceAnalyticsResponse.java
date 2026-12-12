package com.financas.analytics;

import java.util.List;

public record BalanceAnalyticsResponse(
        AnalyticsPeriod period,
        int year,
        Integer month,
        long totalIncomeCents,
        long totalExpenseCents,
        long netBalanceCents,
        List<BalanceBucketResponse> buckets
) {
}
