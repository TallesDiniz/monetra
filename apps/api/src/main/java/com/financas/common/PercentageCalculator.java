package com.financas.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Deterministic percentage calculations (largest remainder distribution and HALF_UP rounding).
 */
public final class PercentageCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private PercentageCalculator() {
    }

    /**
     * Distributes integer percentages (0..100) across the given non-negative amounts using
     * the Largest Remainder Method so that the sum is always exactly 100 whenever total > 0.
     */
    public static List<Integer> distributePercentages(List<Long> amounts) {
        int n = amounts.size();
        if (n == 0) {
            return List.of();
        }
        long total = 0L;
        for (Long a : amounts) {
            if (a != null && a > 0L) {
                total = Math.addExact(total, a);
            }
        }
        if (total <= 0L) {
            List<Integer> zeros = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                zeros.add(0);
            }
            return zeros;
        }

        int[] floors = new int[n];
        long[] remainders = new long[n];
        int floorSum = 0;

        for (int i = 0; i < n; i++) {
            long val = amounts.get(i) != null && amounts.get(i) > 0L ? amounts.get(i) : 0L;
            if (val == 0L) {
                floors[i] = 0;
                remainders[i] = 0L;
                continue;
            }
            // Use BigDecimal / long safe math via BigInteger to avoid overflow on large amounts
            java.math.BigInteger scaled = java.math.BigInteger.valueOf(val).multiply(java.math.BigInteger.valueOf(100));
            java.math.BigInteger[] divRem = scaled.divideAndRemainder(java.math.BigInteger.valueOf(total));
            floors[i] = divRem[0].intValueExact();
            remainders[i] = divRem[1].longValueExact();
            floorSum += floors[i];
        }

        int leftover = 100 - floorSum;
        if (leftover > 0) {
            List<Integer> indices = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                if (amounts.get(i) != null && amounts.get(i) > 0L) {
                    indices.add(i);
                }
            }
            indices.sort(Comparator
                    .comparingLong((Integer i) -> remainders[i]).reversed()
                    .thenComparing(Comparator.comparingLong((Integer i) -> amounts.get(i)).reversed())
                    .thenComparingInt(i -> i));

            for (int k = 0; k < leftover && k < indices.size(); k++) {
                floors[indices.get(k)] += 1;
            }
        }

        List<Integer> result = new ArrayList<>(n);
        for (int f : floors) {
            result.add(f);
        }
        return result;
    }

    /**
     * Calculates progress percentage (0..100) using HALF_UP rounding.
     * Caps at 99% while currentCents < targetCents so incomplete goals never show 100%.
     */
    public static int calculateRoundedPercent(long currentCents, long targetCents) {
        if (currentCents <= 0L || targetCents <= 0L) {
            return 0;
        }
        if (currentCents >= targetCents) {
            return 100;
        }
        int rounded = BigDecimal.valueOf(currentCents)
                .multiply(HUNDRED)
                .divide(BigDecimal.valueOf(targetCents), 0, RoundingMode.HALF_UP)
                .intValueExact();
        return Math.min(99, rounded);
    }

    /**
     * Calculates profit/loss percentage with 2 decimal places (HALF_UP).
     * Returns null when investedCents <= 0.
     */
    public static Double calculateProfitPercent(long profitLossCents, long investedCents) {
        if (investedCents <= 0L) {
            return null;
        }
        return BigDecimal.valueOf(profitLossCents)
                .multiply(HUNDRED)
                .divide(BigDecimal.valueOf(investedCents), 2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
