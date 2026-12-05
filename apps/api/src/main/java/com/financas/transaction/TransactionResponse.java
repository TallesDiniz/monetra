package com.financas.transaction;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record TransactionResponse(
        Long id,
        TransactionType type,
        Long accountId,
        String accountName,
        Long categoryId,
        String categoryName,
        String description,
        long amountCents,
        LocalDate date,
        OffsetDateTime createdAt
) {
    public static TransactionResponse from(
            Transaction transaction,
            String accountName,
            String categoryName) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getType(),
                transaction.getAccountId(),
                accountName,
                transaction.getCategoryId(),
                categoryName,
                transaction.getDescription(),
                transaction.getAmountCents(),
                transaction.getDate(),
                transaction.getCreatedAt()
        );
    }
}
