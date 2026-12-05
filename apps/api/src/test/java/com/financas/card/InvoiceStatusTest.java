package com.financas.card;

import static org.assertj.core.api.Assertions.assertThat;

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
}
