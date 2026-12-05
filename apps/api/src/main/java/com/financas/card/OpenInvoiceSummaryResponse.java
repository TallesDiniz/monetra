package com.financas.card;

import java.time.LocalDate;

public record OpenInvoiceSummaryResponse(
        Long invoiceId,
        Long creditCardId,
        String creditCardName,
        String yearMonth,
        LocalDate closingDate,
        LocalDate dueDate,
        long totalAmountCents,
        long paidAmountCents,
        long remainingAmountCents,
        InvoiceStatus status
) {
}
