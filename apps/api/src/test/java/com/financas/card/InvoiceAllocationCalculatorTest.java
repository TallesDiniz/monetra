package com.financas.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class InvoiceAllocationCalculatorTest {

    @Test
    void provesReadmeExample3CumulativeAllocationWithLargestRemainder() {
        // README Example 3:
        // Invoice total = R$ 100,00 (10000 cents)
        // Category A (id=1): 5000, Category B (id=2): 3000, Category C (id=3): 2000
        Map<Long, Long> subtotals = Map.of(1L, 5000L, 2L, 3000L, 3L, 2000L);

        // Payment 1: 3333 cents -> A=1666, B=1000, C=667 (sum=3333)
        Map<Long, Long> payment1 = InvoiceAllocationCalculator.calculateIncrementalAllocation(
                subtotals,
                0L,
                3333L,
                Map.of()
        );
        assertThat(payment1).containsExactly(
                Map.entry(1L, 1666L),
                Map.entry(2L, 1000L),
                Map.entry(3L, 667L)
        );
        assertThat(sumValues(payment1)).isEqualTo(3333L);

        // Payment 2: 6667 cents -> A=3334, B=2000, C=1333 (sum=6667)
        Map<Long, Long> payment2 = InvoiceAllocationCalculator.calculateIncrementalAllocation(
                subtotals,
                3333L,
                6667L,
                payment1
        );
        assertThat(payment2).containsExactly(
                Map.entry(1L, 3334L),
                Map.entry(2L, 2000L),
                Map.entry(3L, 1333L)
        );
        assertThat(sumValues(payment2)).isEqualTo(6667L);

        // Total across payments closes to the exact cent for every category
        assertThat(payment1.get(1L) + payment2.get(1L)).isEqualTo(5000L);
        assertThat(payment1.get(2L) + payment2.get(2L)).isEqualTo(3000L);
        assertThat(payment1.get(3L) + payment2.get(3L)).isEqualTo(2000L);
    }

    @Test
    void breaksRemainderTiesDeterministicallyBySmallestCategoryId() {
        // 3 equal categories (id=10, 20, 30) with 1000 cents each (total=3000)
        // Payment of 100 cents -> each gets floor=33, rem=1000 -> missing 1 cent goes to smallest id (10)
        Map<Long, Long> subtotals = Map.of(30L, 1000L, 10L, 1000L, 20L, 1000L);

        Map<Long, Long> alloc = InvoiceAllocationCalculator.calculateIncrementalAllocation(
                subtotals,
                0L,
                100L,
                Map.of()
        );

        assertThat(alloc).containsExactly(
                Map.entry(10L, 34L),
                Map.entry(20L, 33L),
                Map.entry(30L, 33L)
        );
    }

    @Test
    void allocatesExactSubtotalsOnSingleFullPayment() {
        Map<Long, Long> subtotals = Map.of(1L, 4599L, 2L, 5401L);

        Map<Long, Long> alloc = InvoiceAllocationCalculator.calculateIncrementalAllocation(
                subtotals,
                0L,
                10000L,
                Map.of()
        );

        assertThat(alloc).containsExactly(
                Map.entry(1L, 4599L),
                Map.entry(2L, 5401L)
        );
    }

    @Test
    void handlesAlabamaParadoxEdgeCaseWithoutNegativeAllocationsAndClosesExact() {
        // Classic Hamilton/Alabama paradox case: subtotals 46, 46, 8 (total=100)
        // At P=5: floors 2,2,0 -> missing 1 -> cat 3 gets it (2, 2, 1)
        // At P=6: exact Hamilton would give (3, 3, 0), making cat 3 delta = -1
        Map<Long, Long> subtotals = Map.of(1L, 46L, 2L, 46L, 3L, 8L);

        Map<Long, Long> p1 = InvoiceAllocationCalculator.calculateIncrementalAllocation(
                subtotals, 0L, 5L, Map.of()
        );
        assertThat(sumValues(p1)).isEqualTo(5L);
        assertThat(p1.values()).allMatch(v -> v > 0L);

        Map<Long, Long> p2 = InvoiceAllocationCalculator.calculateIncrementalAllocation(
                subtotals, 5L, 1L, p1
        );
        assertThat(sumValues(p2)).isEqualTo(1L);
        assertThat(p2.values()).allMatch(v -> v > 0L);

        Map<Long, Long> cumulativeAfterP2 = merge(p1, p2);
        Map<Long, Long> p3 = InvoiceAllocationCalculator.calculateIncrementalAllocation(
                subtotals, 6L, 94L, cumulativeAfterP2
        );
        assertThat(sumValues(p3)).isEqualTo(94L);
        assertThat(p3.values()).allMatch(v -> v > 0L);

        Map<Long, Long> finalCumulative = merge(cumulativeAfterP2, p3);
        assertThat(finalCumulative).containsExactlyInAnyOrderEntriesOf(subtotals);
    }

    @Test
    void rejectsOverpaymentOrInvalidInputs() {
        Map<Long, Long> subtotals = Map.of(1L, 5000L);

        assertThatThrownBy(() -> InvoiceAllocationCalculator.calculateIncrementalAllocation(
                subtotals, 3000L, 2001L, Map.of(1L, 3000L)
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> InvoiceAllocationCalculator.calculateIncrementalAllocation(
                subtotals, 0L, 0L, Map.of()
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> InvoiceAllocationCalculator.calculateIncrementalAllocation(
                Map.of(), 0L, 100L, Map.of()
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void normalizesCategorySubtotalsWithNegativeRefundCreditExactToTheCent() {
        // Food (id=1): 6000, Transport (id=2): 4000, Others refund (id=3): -2000 -> net=8000
        Map<Long, Long> raw = Map.of(1L, 6000L, 2L, 4000L, 3L, -2000L);
        Map<Long, Long> normalized = InvoiceAllocationCalculator.normalizeCategorySubtotals(raw);

        assertThat(normalized).containsExactly(
                Map.entry(1L, 4800L),
                Map.entry(2L, 3200L)
        );
        assertThat(sumValues(normalized)).isEqualTo(8000L);
    }

    private long sumValues(Map<Long, Long> map) {
        return map.values().stream().mapToLong(Long::longValue).sum();
    }

    private Map<Long, Long> merge(Map<Long, Long> a, Map<Long, Long> b) {
        Map<Long, Long> merged = new LinkedHashMap<>(a);
        b.forEach((k, v) -> merged.merge(k, v, Long::sum));
        return merged;
    }
}
