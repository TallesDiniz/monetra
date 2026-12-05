package com.financas.card;

import java.time.LocalDate;

public record InvoiceItemResponse(
        Long installmentId,
        Long purchaseId,
        String description,
        Long categoryId,
        String categoryName,
        LocalDate purchaseDate,
        int installmentNumber,
        int installmentCount,
        long amountCents
) {
}
