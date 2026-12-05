package com.financas.card;

import org.springframework.stereotype.Component;

@Component
public class NoOpInvoicePaymentLookupPort implements InvoicePaymentLookupPort {

    @Override
    public long getTotalPaidCents(Long invoiceId) {
        return 0L;
    }

    @Override
    public long getTotalPaidCentsForCard(Long userId, Long creditCardId) {
        return 0L;
    }
}
