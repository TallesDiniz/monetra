package com.financas.transaction;

import com.financas.category.CategoryUsagePort;
import org.springframework.stereotype.Component;

@Component
public class TransactionCategoryUsagePort implements CategoryUsagePort {

    private final TransactionRepository transactionRepository;

    public TransactionCategoryUsagePort(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Override
    public boolean hasHistory(Long userId, Long categoryId) {
        return transactionRepository.existsByUserIdAndCategoryId(userId, categoryId);
    }
}
