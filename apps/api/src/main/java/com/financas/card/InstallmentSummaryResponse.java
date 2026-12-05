package com.financas.card;

public record InstallmentSummaryResponse(
        Long id,
        int installmentNumber,
        Long invoiceId,
        String invoiceYearMonth,
        long amountCents
) {
}
