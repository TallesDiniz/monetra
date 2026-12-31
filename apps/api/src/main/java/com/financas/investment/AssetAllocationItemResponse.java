package com.financas.investment;

public record AssetAllocationItemResponse(
        InvestmentClass assetClass,
        String label,
        long totalValueCents,
        int percentage
) {
}
