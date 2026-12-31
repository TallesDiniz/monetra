package com.financas.investment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateInvestmentMovementRequest(
        @NotNull(message = "O tipo da movimentação é obrigatório.")
        InvestmentMovementType type,

        @NotNull(message = "O valor é obrigatório.")
        @Positive(message = "O valor deve ser maior que zero.")
        Long amountCents,

        @NotNull(message = "A data da movimentação é obrigatória.")
        LocalDate movementDate,

        @Size(max = 255, message = "A observação deve ter no máximo 255 caracteres.")
        String note
) {
}
