package com.financas.account;

import java.time.OffsetDateTime;

public record AccountResponse(
        Long id,
        String name,
        long initialBalanceCents,
        long currentBalanceCents,
        boolean archived,
        OffsetDateTime archivedAt,
        OffsetDateTime createdAt
) {
    public static AccountResponse from(Account account, long currentBalanceCents) {
        return new AccountResponse(
                account.getId(),
                account.getName(),
                account.getInitialBalanceCents(),
                currentBalanceCents,
                account.getArchivedAt() != null,
                account.getArchivedAt(),
                account.getCreatedAt()
        );
    }
}
