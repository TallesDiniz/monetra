package com.financas.analytics;

import com.financas.transaction.TransactionType;
import java.util.List;

public record CategoryAnalyticsResponse(
        AnalyticsPeriod period,
        int year,
        Integer month,
        TransactionType type,
        long totalAmountCents,
        long previousTotalAmountCents,
        long deltaAmountCents,
        Integer deltaPercentage,
        List<CategoryBreakdownItemResponse> categories,
        List<CategoryBreakdownItemResponse> categoryChanges
) {
}
