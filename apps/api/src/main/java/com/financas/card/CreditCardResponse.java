package com.financas.card;

import java.time.OffsetDateTime;

public record CreditCardResponse(
        Long id,
        String name,
        long limitCents,
        long usedLimitCents,
        long remainingLimitCents,
        int closingDay,
        int dueDay,
        boolean archived,
        OffsetDateTime archivedAt,
        OffsetDateTime createdAt
) {
    public static CreditCardResponse from(CreditCard card, long usedLimitCents) {
        long safeUsed = Math.max(0L, usedLimitCents);
        return new CreditCardResponse(
                card.getId(),
                card.getName(),
                card.getLimitCents(),
                safeUsed,
                card.getLimitCents() - safeUsed,
                card.getClosingDay(),
                card.getDueDay(),
                card.getArchivedAt() != null,
                card.getArchivedAt(),
                card.getCreatedAt()
        );
    }
}
