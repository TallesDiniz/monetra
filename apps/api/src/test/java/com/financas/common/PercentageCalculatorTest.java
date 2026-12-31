package com.financas.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PercentageCalculatorTest {

    @Test
    void distributesPercentagesWithLargestRemainderSoSumIsAlways100() {
        // Equal thirds: 33.33% each -> [34, 33, 33] (sum = 100)
        List<Integer> thirds = PercentageCalculator.distributePercentages(List.of(1000L, 1000L, 1000L));
        assertThat(thirds).containsExactly(34, 33, 33);
        assertThat(thirds.stream().mapToInt(Integer::intValue).sum()).isEqualTo(100);

        // Auditor case: 66.6% + 23.8% + 9.5% -> 67 + 24 + 9 = 100 (previously 66 + 23 + 9 = 98)
        List<Integer> categories = PercentageCalculator.distributePercentages(List.of(350000L, 125000L, 50000L));
        assertThat(categories.stream().mapToInt(Integer::intValue).sum()).isEqualTo(100);
        assertThat(categories).containsExactly(67, 24, 9);

        // Allocation case: 22450 / 32100 (69.94%) + 9650 / 32100 (30.06%) -> 70 + 30 = 100
        List<Integer> allocation = PercentageCalculator.distributePercentages(List.of(2245000L, 965000L));
        assertThat(allocation).containsExactly(70, 30);
        assertThat(allocation.stream().mapToInt(Integer::intValue).sum()).isEqualTo(100);

        // All zeros returns zeros
        assertThat(PercentageCalculator.distributePercentages(List.of(0L, 0L))).containsExactly(0, 0);
    }

    @Test
    void calculatesRoundedPercentConsistentWithHalfUpAndCapsIncompleteAt99() {
        // R$ 5.000 / R$ 30.000 = 16.67% -> 17% (not 16%)
        assertThat(PercentageCalculator.calculateRoundedPercent(500000L, 3000000L)).isEqualTo(17);
        assertThat(PercentageCalculator.calculateRoundedPercent(0L, 3000000L)).isEqualTo(0);
        assertThat(PercentageCalculator.calculateRoundedPercent(3000000L, 3000000L)).isEqualTo(100);
        // 99.9% while still incomplete is capped at 99%
        assertThat(PercentageCalculator.calculateRoundedPercent(99999L, 100000L)).isEqualTo(99);
    }

    @Test
    void calculatesProfitPercentWithTwoDecimalPlaces() {
        assertThat(PercentageCalculator.calculateProfitPercent(110000L, 3100000L)).isEqualTo(3.55);
        assertThat(PercentageCalculator.calculateProfitPercent(-35000L, 1000000L)).isEqualTo(-3.5);
        assertThat(PercentageCalculator.calculateProfitPercent(10000L, 100000L)).isEqualTo(10.0);
        assertThat(PercentageCalculator.calculateProfitPercent(5000L, 0L)).isNull();
    }
}
