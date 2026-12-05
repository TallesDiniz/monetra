package com.financas.card;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record CardPurchaseResponse(
        Long id,
        Long creditCardId,
        Long categoryId,
        String categoryName,
        String description,
        long totalAmountCents,
        int installmentCount,
        LocalDate purchaseDate,
        boolean limitExceededWarning,
        String warningMessage,
        List<InstallmentSummaryResponse> installments,
        OffsetDateTime createdAt
) {
}
