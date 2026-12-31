package com.financas.investment;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record InvestmentMovementResponse(
        Long id,
        InvestmentMovementType type,
        long amountCents,
        LocalDate movementDate,
        String note,
        OffsetDateTime createdAt
) {
    public static InvestmentMovementResponse from(InvestmentMovement movement) {
        return new InvestmentMovementResponse(
                movement.getId(),
                movement.getType(),
                movement.getAmountCents(),
                movement.getMovementDate(),
                movement.getNote(),
                movement.getCreatedAt()
        );
    }
}
