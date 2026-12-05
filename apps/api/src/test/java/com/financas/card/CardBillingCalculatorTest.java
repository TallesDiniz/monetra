package com.financas.card;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;

class CardBillingCalculatorTest {

    @Test
    void readmeExample1ClosingDay10() {
        assertThat(CardBillingCalculator.resolveFirstInvoiceMonth(LocalDate.of(2027, 3, 9), 10))
                .isEqualTo(YearMonth.of(2027, 3));
        assertThat(CardBillingCalculator.resolveFirstInvoiceMonth(LocalDate.of(2027, 3, 10), 10))
                .isEqualTo(YearMonth.of(2027, 4));
        assertThat(CardBillingCalculator.resolveFirstInvoiceMonth(LocalDate.of(2027, 3, 15), 10))
                .isEqualTo(YearMonth.of(2027, 4));
    }

    @Test
    void readmeExample1ClosingDay31InShortMonthsAndLeapYear() {
        // Non-leap February 2027 (28 days -> effective closing day is 28)
        assertThat(CardBillingCalculator.resolveFirstInvoiceMonth(LocalDate.of(2027, 2, 27), 31))
                .isEqualTo(YearMonth.of(2027, 2));
        assertThat(CardBillingCalculator.resolveFirstInvoiceMonth(LocalDate.of(2027, 2, 28), 31))
                .isEqualTo(YearMonth.of(2027, 3));

        // Leap February 2028 (29 days -> effective closing day is 29)
        assertThat(CardBillingCalculator.resolveFirstInvoiceMonth(LocalDate.of(2028, 2, 28), 31))
                .isEqualTo(YearMonth.of(2028, 2));
        assertThat(CardBillingCalculator.resolveFirstInvoiceMonth(LocalDate.of(2028, 2, 29), 31))
                .isEqualTo(YearMonth.of(2028, 3));
    }

    @Test
    void readmeExample2InstallmentSplitWithRemainderOnFirstInstallment() {
        List<Long> installments = CardBillingCalculator.splitInstallments(10000L, 3);

        assertThat(installments).containsExactly(3334L, 3333L, 3333L);
        assertThat(installments.stream().mapToLong(Long::longValue).sum()).isEqualTo(10000L);
    }

    @Test
    void splitsExactDivisionAndSingleInstallmentWithoutRemainder() {
        assertThat(CardBillingCalculator.splitInstallments(12000L, 4))
                .containsExactly(3000L, 3000L, 3000L, 3000L);
        assertThat(CardBillingCalculator.splitInstallments(5000L, 1))
                .containsExactly(5000L);
        assertThat(CardBillingCalculator.splitInstallments(100L, 3))
                .containsExactly(34L, 33L, 33L);
    }
}
