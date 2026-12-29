package com.financas.goal;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateGoalRequest(
        @NotBlank(message = "O título da meta é obrigatório.")
        @Size(max = 140, message = "O título deve ter no máximo 140 caracteres.")
        String title,

        @Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres.")
        String description,

        @NotNull(message = "O tipo da meta é obrigatório.")
        GoalType type,

        GoalPriority priority,

        @Min(value = 0, message = "O valor alvo não pode ser negativo.")
        Long targetAmountCents,

        @Min(value = 0, message = "O valor atual não pode ser negativo.")
        Long currentAmountCents,

        Long linkedAccountId,

        LocalDate targetDate
) {
}
