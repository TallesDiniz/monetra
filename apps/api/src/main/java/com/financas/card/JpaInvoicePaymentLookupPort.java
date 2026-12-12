package com.financas.card;

import org.springframework.stereotype.Component;

@Component
public class JpaInvoicePaymentLookupPort implements InvoicePaymentLookupPort {

    private final InvoicePaymentRepository paymentRepository;

    public JpaInvoicePaymentLookupPort(InvoicePaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Override
    public long getTotalPaidCents(Long invoiceId) {
        return paymentRepository.sumAmountCentsByInvoiceId(invoiceId);
    }

    @Override
    public long getTotalPaidCentsForCard(Long userId, Long creditCardId) {
        return paymentRepository.sumAmountCentsByUserIdAndCreditCardId(userId, creditCardId);
    }
}
