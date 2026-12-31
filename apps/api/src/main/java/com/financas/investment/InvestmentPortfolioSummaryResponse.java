package com.financas.investment;

import java.util.List;

public record InvestmentPortfolioSummaryResponse(
        long totalInvestedCents,
        long totalCurrentValueCents,
        long totalProfitLossCents,
        Integer totalProfitLossPercent,
        List<AssetAllocationItemResponse> allocation,
        MarketRatesResponse rates,
        List<InvestmentResponse> investments
) {
}
