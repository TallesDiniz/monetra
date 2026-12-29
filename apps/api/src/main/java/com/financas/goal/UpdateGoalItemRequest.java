package com.financas.goal;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateGoalItemRequest(
        @Size(max = 140, message = "O nome do item deve ter no máximo 140 caracteres.")
        String title,

        @Min(value = 0, message = "O custo estimado não pode ser negativo.")
        Long estimatedCostCents,

        Boolean purchased
) {
}
