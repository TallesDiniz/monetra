package com.financas.card;

/**
 * Calculated invoice status (RN06). Never persisted in the database.
 */
public enum InvoiceStatus {
    OPEN,
    PARTIAL,
    PAID;

    public static InvoiceStatus calculate(long totalAmountCents, long paidAmountCents) {
        if (totalAmountCents > 0L && paidAmountCents >= totalAmountCents) {
            return PAID;
        }
        if (paidAmountCents > 0L) {
            return PARTIAL;
        }
        return OPEN;
    }
}
