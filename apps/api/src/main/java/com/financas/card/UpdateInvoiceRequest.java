package com.financas.card;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record UpdateInvoiceRequest(
        @NotNull(message = "A data de fechamento é obrigatória.")
        LocalDate closingDate,

        @NotNull(message = "A data de vencimento é obrigatória.")
        LocalDate dueDate,

        @NotNull(message = "O valor total da fatura é obrigatório.")
        @Min(value = 0, message = "O valor total da fatura não pode ser negativo.")
        Long totalAmountCents
) {
}
