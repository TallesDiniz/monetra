package com.financas.card;

import com.financas.account.AccountMovementPort;
import org.springframework.stereotype.Component;

/**
 * Reflects invoice payments as debits on the source account (RN02)
 * and marks the account as having financial movements (RN10).
 */
@Component
public class InvoicePaymentAccountMovementPort implements AccountMovementPort {

    private final InvoicePaymentRepository paymentRepository;

    public InvoicePaymentAccountMovementPort(InvoicePaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Override
    public long getNetMovementsCents(Long userId, Long accountId) {
        long totalPaidOutCents = paymentRepository.sumAmountCentsByUserIdAndAccountId(userId, accountId);
        return Math.negateExact(totalPaidOutCents);
    }

    @Override
    public boolean hasMovements(Long userId, Long accountId) {
        return paymentRepository.existsByUserIdAndAccountId(userId, accountId);
    }
}
