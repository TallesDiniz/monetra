package com.financas.card;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class InvoiceStatusTest {

    @Test
    void calculatesOpenPartialAndPaidPerRn06() {
        assertThat(InvoiceStatus.calculate(10000L, 0L)).isEqualTo(InvoiceStatus.OPEN);
        assertThat(InvoiceStatus.calculate(0L, 0L)).isEqualTo(InvoiceStatus.OPEN);
        assertThat(InvoiceStatus.calculate(10000L, 1L)).isEqualTo(InvoiceStatus.PARTIAL);
        assertThat(InvoiceStatus.calculate(10000L, 9999L)).isEqualTo(InvoiceStatus.PARTIAL);
        assertThat(InvoiceStatus.calculate(10000L, 10000L)).isEqualTo(InvoiceStatus.PAID);
        assertThat(InvoiceStatus.calculate(10000L, 12000L)).isEqualTo(InvoiceStatus.PAID);
    }

    @Test
    void calculatesOverdueWhenPastDueDateAndNotFullyPaid() {
        LocalDate dueDate = LocalDate.of(2026, 12, 12);
        LocalDate onDueDate = LocalDate.of(2026, 12, 12);
        LocalDate afterDueDate = LocalDate.of(2026, 12, 13);

        // On due date is still OPEN / PARTIAL
        assertThat(InvoiceStatus.calculate(10000L, 0L, dueDate, onDueDate)).isEqualTo(InvoiceStatus.OPEN);
        assertThat(InvoiceStatus.calculate(10000L, 4000L, dueDate, onDueDate)).isEqualTo(InvoiceStatus.PARTIAL);

        // After due date without full payment is OVERDUE
        assertThat(InvoiceStatus.calculate(10000L, 0L, dueDate, afterDueDate)).isEqualTo(InvoiceStatus.OVERDUE);
        assertThat(InvoiceStatus.calculate(10000L, 4000L, dueDate, afterDueDate)).isEqualTo(InvoiceStatus.OVERDUE);

        // After due date but fully paid is PAID
        assertThat(InvoiceStatus.calculate(10000L, 10000L, dueDate, afterDueDate)).isEqualTo(InvoiceStatus.PAID);

        // Empty invoice after due date remains OPEN
        assertThat(InvoiceStatus.calculate(0L, 0L, dueDate, afterDueDate)).isEqualTo(InvoiceStatus.OPEN);
    }
}
