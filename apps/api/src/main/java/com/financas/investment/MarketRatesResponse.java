package com.financas.investment;

public record MarketRatesResponse(
        String selicAnnualPercent,
        String cdiAnnualPercent,
        String source
) {
}
