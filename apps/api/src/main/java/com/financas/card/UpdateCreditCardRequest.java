package com.financas.card;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateCreditCardRequest(
        @NotBlank(message = "O nome do cartão é obrigatório.")
        @Size(max = 100, message = "O nome do cartão deve ter no máximo 100 caracteres.")
        String name,

        @NotNull(message = "O limite do cartão é obrigatório.")
        @Positive(message = "O limite do cartão deve ser maior que zero.")
        Long limitCents,

        @NotNull(message = "O dia de fechamento é obrigatório.")
        @Min(value = 1, message = "O dia de fechamento deve estar entre 1 e 31.")
        @Max(value = 31, message = "O dia de fechamento deve estar entre 1 e 31.")
        Integer closingDay,

        @NotNull(message = "O dia de vencimento é obrigatório.")
        @Min(value = 1, message = "O dia de vencimento deve estar entre 1 e 31.")
        @Max(value = 31, message = "O dia de vencimento deve estar entre 1 e 31.")
        Integer dueDay,

        @Size(max = 32, message = "O código do banco deve ter no máximo 32 caracteres.")
        String bankCode
) {
    public UpdateCreditCardRequest(String name, Long limitCents, Integer closingDay, Integer dueDay) {
        this(name, limitCents, closingDay, dueDay, "OTHER");
    }
}
