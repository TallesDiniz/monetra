package com.financas.investment;

import java.time.OffsetDateTime;

public record InvestmentResponse(
        Long id,
        String name,
        String ticker,
        InvestmentClass assetClass,
        String assetClassLabel,
        String institution,
        long investedAmountCents,
        long currentValueCents,
        long profitLossCents,
        Double profitLossPercent,
        Integer cdiPercentage,
        long movementCount,
        String notes,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
