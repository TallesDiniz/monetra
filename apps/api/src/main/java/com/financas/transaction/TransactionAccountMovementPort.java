package com.financas.transaction;

import com.financas.account.AccountMovementPort;
import org.springframework.stereotype.Component;

@Component
public class TransactionAccountMovementPort implements AccountMovementPort {

    private final TransactionRepository transactionRepository;

    public TransactionAccountMovementPort(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Override
    public long getNetMovementsCents(Long userId, Long accountId) {
        return transactionRepository.sumNetAmountCentsByUserIdAndAccountId(userId, accountId);
    }

    @Override
    public boolean hasMovements(Long userId, Long accountId) {
        return transactionRepository.existsByUserIdAndAccountId(userId, accountId);
    }
}
