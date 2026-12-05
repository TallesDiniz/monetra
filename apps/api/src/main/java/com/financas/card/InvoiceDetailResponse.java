package com.financas.card;

import java.time.LocalDate;
import java.util.List;

public record InvoiceDetailResponse(
        Long invoiceId,
        Long creditCardId,
        String creditCardName,
        String yearMonth,
        LocalDate closingDate,
        LocalDate dueDate,
        long totalAmountCents,
        long paidAmountCents,
        long remainingAmountCents,
        InvoiceStatus status,
        List<InvoiceItemResponse> items
) {
}
