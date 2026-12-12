package com.financas.analytics;

public record CategoryBreakdownItemResponse(
        Long categoryId,
        String categoryName,
        long amountCents,
        int percentage
) {
}
