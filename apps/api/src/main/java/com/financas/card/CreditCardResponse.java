package com.financas.card;

import java.time.OffsetDateTime;

public record CreditCardResponse(
        Long id,
        String name,
        long limitCents,
        int closingDay,
        int dueDay,
        boolean archived,
        OffsetDateTime archivedAt,
        OffsetDateTime createdAt
) {
    public static CreditCardResponse from(CreditCard card) {
        return new CreditCardResponse(
                card.getId(),
                card.getName(),
                card.getLimitCents(),
                card.getClosingDay(),
                card.getDueDay(),
                card.getArchivedAt() != null,
                card.getArchivedAt(),
                card.getCreatedAt()
        );
    }
}
