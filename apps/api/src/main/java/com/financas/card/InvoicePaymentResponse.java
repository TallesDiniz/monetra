package com.financas.card;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record InvoicePaymentResponse(
        Long id,
        Long invoiceId,
        Long accountId,
        String accountName,
        long amountCents,
        LocalDate paymentDate,
        OffsetDateTime createdAt,
        long invoiceTotalAmountCents,
        long invoicePaidAmountCents,
        long invoiceRemainingAmountCents,
        InvoiceStatus invoiceStatus,
        List<InvoicePaymentAllocationResponse> allocations
) {
}
