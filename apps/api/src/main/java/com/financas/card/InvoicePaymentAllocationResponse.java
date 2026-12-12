package com.financas.card;

public record InvoicePaymentAllocationResponse(
        Long categoryId,
        String categoryName,
        long amountCents
) {
}
