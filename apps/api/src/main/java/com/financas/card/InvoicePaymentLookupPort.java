package com.financas.card;

/**
 * Port for querying payments registered against invoices (implemented in E5-01).
 */
public interface InvoicePaymentLookupPort {

    long getTotalPaidCents(Long invoiceId);

    long getTotalPaidCentsForCard(Long userId, Long creditCardId);

    default boolean hasAnyPayment(Long invoiceId) {
        return getTotalPaidCents(invoiceId) > 0L;
    }
}
