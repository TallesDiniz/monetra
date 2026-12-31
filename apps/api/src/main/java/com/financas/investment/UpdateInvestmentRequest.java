package com.financas.investment;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateInvestmentRequest(
        @NotBlank(message = "O nome do investimento é obrigatório.")
        @Size(max = 140, message = "O nome deve ter no máximo 140 caracteres.")
        String name,

        @Size(max = 24, message = "O ticker deve ter no máximo 24 caracteres.")
        String ticker,

        @NotNull(message = "A classe do ativo é obrigatória.")
        InvestmentClass assetClass,

        @Size(max = 80, message = "A instituição deve ter no máximo 80 caracteres.")
        String institution,

        @NotNull(message = "O valor aportado é obrigatório.")
        @Min(value = 0, message = "O valor aportado não pode ser negativo.")
        Long investedAmountCents,

        @NotNull(message = "O valor atual é obrigatório.")
        @Min(value = 0, message = "O valor atual não pode ser negativo.")
        Long currentValueCents,

        @Min(value = 1, message = "O percentual do CDI deve ser maior que zero.")
        @Max(value = 500, message = "O percentual do CDI deve ser no máximo 500%.")
        Integer cdiPercentage,

        @Size(max = 500, message = "As observações devem ter no máximo 500 caracteres.")
        String notes
) {
}
