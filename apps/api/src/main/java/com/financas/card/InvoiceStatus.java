package com.financas.card;

import java.time.LocalDate;

/**
 * Calculated invoice status (RN06). Never persisted in the database.
 */
public enum InvoiceStatus {
    OPEN,
    PARTIAL,
    PAID,
    OVERDUE;

    public static InvoiceStatus calculate(long totalAmountCents, long paidAmountCents) {
        return calculate(totalAmountCents, paidAmountCents, null, null);
    }

    public static InvoiceStatus calculate(
            long totalAmountCents,
            long paidAmountCents,
            LocalDate dueDate,
            LocalDate today) {
        if (totalAmountCents > 0L && paidAmountCents >= totalAmountCents) {
            return PAID;
        }
        if (totalAmountCents > 0L && dueDate != null && today != null && today.isAfter(dueDate)) {
            return OVERDUE;
        }
        if (paidAmountCents > 0L) {
            return PARTIAL;
        }
        return OPEN;
    }
}
