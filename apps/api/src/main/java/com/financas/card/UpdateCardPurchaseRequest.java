package com.financas.card;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record UpdateCardPurchaseRequest(
        @NotNull(message = "A categoria é obrigatória.")
        Long categoryId,

        @NotBlank(message = "A descrição é obrigatória.")
        @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres.")
        String description,

        @NotNull(message = "O valor total é obrigatório.")
        @Positive(message = "O valor total deve ser maior que zero.")
        Long totalAmountCents,

        @NotNull(message = "O número de parcelas é obrigatório.")
        @Min(value = 1, message = "O número de parcelas deve ser pelo menos 1.")
        @Max(value = 99, message = "O número máximo de parcelas é 99.")
        Integer installmentCount,

        @NotNull(message = "A data da compra é obrigatória.")
        LocalDate purchaseDate
) {
}
