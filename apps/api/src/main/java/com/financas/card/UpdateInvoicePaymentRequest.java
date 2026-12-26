package com.financas.card;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

public record UpdateInvoicePaymentRequest(
        @NotNull(message = "A conta de pagamento é obrigatória.")
        Long accountId,

        @NotNull(message = "O valor do pagamento é obrigatório.")
        @Positive(message = "O valor do pagamento deve ser maior que zero.")
        Long amountCents,

        @NotNull(message = "A data do pagamento é obrigatória.")
        LocalDate paymentDate
) {
}
