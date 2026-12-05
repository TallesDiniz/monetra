package com.financas.transaction;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateTransactionRequest(
        @NotNull(message = "O tipo da transação é obrigatório.")
        TransactionType type,

        @NotNull(message = "A conta é obrigatória.")
        Long accountId,

        @NotNull(message = "A categoria é obrigatória.")
        Long categoryId,

        @NotBlank(message = "A descrição é obrigatória.")
        @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres.")
        String description,

        @NotNull(message = "O valor é obrigatório.")
        @Positive(message = "O valor deve ser maior que zero.")
        Long amountCents,

        @NotNull(message = "A data é obrigatória.")
        LocalDate date
) {
}
