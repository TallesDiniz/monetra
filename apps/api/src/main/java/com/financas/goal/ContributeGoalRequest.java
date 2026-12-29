package com.financas.goal;

import jakarta.validation.constraints.NotNull;

public record ContributeGoalRequest(
        @NotNull(message = "O valor do aporte é obrigatório.")
        Long amountCents
) {
}
