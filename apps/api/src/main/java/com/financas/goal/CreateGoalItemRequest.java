package com.financas.goal;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateGoalItemRequest(
        @NotBlank(message = "O nome do item é obrigatório.")
        @Size(max = 140, message = "O nome do item deve ter no máximo 140 caracteres.")
        String title,

        @Min(value = 0, message = "O custo estimado não pode ser negativo.")
        Long estimatedCostCents
) {
}
