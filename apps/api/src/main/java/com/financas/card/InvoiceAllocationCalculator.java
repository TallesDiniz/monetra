package com.financas.card;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure domain calculator for RN08: proportional distribution of invoice payments
 * across categories using cumulative allocation + largest remainder method.
 *
 * Uses exact integer arithmetic (BigInteger) — never float or double (RN01).
 */
public final class InvoiceAllocationCalculator {

    private InvoiceAllocationCalculator() {
    }

    /**
     * Computes the incremental allocation (in cents) for a new payment {@code paymentAmountCents}
     * given the invoice category subtotals and previously allocated totals per category.
     *
     * @param categorySubtotalsCents        map of categoryId -> subtotal S_i in the invoice (each > 0)
     * @param previousPaidCents             sum of payments registered before this payment (P_{k-1})
     * @param paymentAmountCents            amount of the current payment (p_k > 0)
     * @param previousAllocationsByCategory map of categoryId -> cumulative already allocated (A_{k-1, i})
     * @return map ordered by categoryId ASC containing only categories with positive incremental allocation
     */
    public static Map<Long, Long> calculateIncrementalAllocation(
            Map<Long, Long> categorySubtotalsCents,
            long previousPaidCents,
            long paymentAmountCents,
            Map<Long, Long> previousAllocationsByCategory) {

        if (categorySubtotalsCents == null || categorySubtotalsCents.isEmpty()) {
            throw new IllegalArgumentException("Invoice must have at least one category subtotal.");
        }
        if (previousPaidCents < 0L) {
            throw new IllegalArgumentException("Previous paid amount cannot be negative.");
        }
        if (paymentAmountCents <= 0L) {
            throw new IllegalArgumentException("Payment amount must be positive.");
        }

        long invoiceTotalCents = 0L;
        for (Long subtotal : categorySubtotalsCents.values()) {
            if (subtotal == null || subtotal <= 0L) {
                throw new IllegalArgumentException("Category subtotal must be positive.");
            }
            invoiceTotalCents = Math.addExact(invoiceTotalCents, subtotal);
        }

        long cumulativePaidCents = Math.addExact(previousPaidCents, paymentAmountCents);
        if (cumulativePaidCents > invoiceTotalCents) {
            throw new IllegalArgumentException("Cumulative paid amount cannot exceed invoice total.");
        }

        BigInteger bigCumulativePaid = BigInteger.valueOf(cumulativePaidCents);
        BigInteger bigTotal = BigInteger.valueOf(invoiceTotalCents);

        List<CategoryShare> shares = new ArrayList<>(categorySubtotalsCents.size());
        long sumFloors = 0L;

        for (Map.Entry<Long, Long> entry : categorySubtotalsCents.entrySet()) {
            long categoryId = entry.getKey();
            long subtotal = entry.getValue();

            BigInteger[] divAndRem = bigCumulativePaid
                    .multiply(BigInteger.valueOf(subtotal))
                    .divideAndRemainder(bigTotal);

            long floor = divAndRem[0].longValueExact();
            BigInteger remainder = divAndRem[1];

            sumFloors = Math.addExact(sumFloors, floor);
            shares.add(new CategoryShare(categoryId, floor, remainder));
        }

        long missingCents = Math.subtractExact(cumulativePaidCents, sumFloors);

        // Largest remainder first; deterministic tie-break by smallest categoryId (RN08)
        shares.sort(Comparator.comparing(CategoryShare::remainder).reversed()
                .thenComparing(CategoryShare::categoryId));

        Map<Long, Long> targetCumulative = new HashMap<>(shares.size());
        for (int i = 0; i < shares.size(); i++) {
            CategoryShare share = shares.get(i);
            long allocated = i < missingCents ? Math.addExact(share.floor(), 1L) : share.floor();
            targetCumulative.put(share.categoryId(), allocated);
        }

        // Compute incremental allocation A_{k,i} - A_{k-1,i}
        Map<Long, Long> deltas = new HashMap<>(shares.size());
        long negativeDeficit = 0L;
        for (CategoryShare share : shares) {
            long prev = previousAllocationsByCategory.getOrDefault(share.categoryId(), 0L);
            long delta = targetCumulative.get(share.categoryId()) - prev;
            if (delta < 0L) {
                // Guard against the rare Hamilton/Alabama paradox so an individual payment
                // never produces a negative category expense while preserving exact sum.
                negativeDeficit = Math.addExact(negativeDeficit, -delta);
                deltas.put(share.categoryId(), 0L);
            } else {
                deltas.put(share.categoryId(), delta);
            }
        }

        if (negativeDeficit > 0L) {
            // Reclaim deficit cents from categories with positive delta, starting from smallest remainder
            for (int i = shares.size() - 1; i >= 0 && negativeDeficit > 0L; i--) {
                long catId = shares.get(i).categoryId();
                long currentDelta = deltas.get(catId);
                if (currentDelta > 0L) {
                    long reduction = Math.min(currentDelta, negativeDeficit);
                    deltas.put(catId, currentDelta - reduction);
                    negativeDeficit -= reduction;
                }
            }
        }

        // Return deterministic order by categoryId ASC, omitting 0-cent entries
        List<Long> sortedCategoryIds = new ArrayList<>(categorySubtotalsCents.keySet());
        sortedCategoryIds.sort(Comparator.naturalOrder());

        Map<Long, Long> result = new LinkedHashMap<>();
        for (Long categoryId : sortedCategoryIds) {
            long delta = deltas.getOrDefault(categoryId, 0L);
            if (delta > 0L) {
                result.put(categoryId, delta);
            }
        }
        return result;
    }

    /**
     * Normalizes raw category subtotals (which may include negative refund entries such as
     * "Estorno na fatura" under "Outros") into strictly positive subtotals summing to the exact
     * net invoice total, absorbing any net negative category credit proportionally across positive
     * categories using exact integer arithmetic + largest remainder.
     */
    public static Map<Long, Long> normalizeCategorySubtotals(Map<Long, Long> rawSubtotalsCents) {
        if (rawSubtotalsCents == null || rawSubtotalsCents.isEmpty()) {
            return Map.of();
        }

        long positiveSum = 0L;
        long negativeCredit = 0L;
        Map<Long, Long> positives = new LinkedHashMap<>();

        for (Map.Entry<Long, Long> entry : rawSubtotalsCents.entrySet()) {
            long value = entry.getValue() == null ? 0L : entry.getValue();
            if (value > 0L) {
                positives.put(entry.getKey(), value);
                positiveSum = Math.addExact(positiveSum, value);
            } else if (value < 0L) {
                negativeCredit = Math.addExact(negativeCredit, -value);
            }
        }

        long netTotal = positiveSum - negativeCredit;
        if (netTotal <= 0L || positives.isEmpty()) {
            return Map.of();
        }
        if (negativeCredit == 0L) {
            return positives;
        }

        BigInteger bigNetTotal = BigInteger.valueOf(netTotal);
        BigInteger bigPositiveSum = BigInteger.valueOf(positiveSum);
        List<CategoryShare> shares = new ArrayList<>(positives.size());
        long sumFloors = 0L;

        for (Map.Entry<Long, Long> entry : positives.entrySet()) {
            BigInteger[] divAndRem = bigNetTotal
                    .multiply(BigInteger.valueOf(entry.getValue()))
                    .divideAndRemainder(bigPositiveSum);
            long floor = divAndRem[0].longValueExact();
            sumFloors = Math.addExact(sumFloors, floor);
            shares.add(new CategoryShare(entry.getKey(), floor, divAndRem[1]));
        }

        long missingCents = Math.subtractExact(netTotal, sumFloors);
        shares.sort(Comparator.comparing(CategoryShare::remainder).reversed()
                .thenComparing(CategoryShare::categoryId));

        Map<Long, Long> adjusted = new HashMap<>(shares.size());
        for (int i = 0; i < shares.size(); i++) {
            CategoryShare share = shares.get(i);
            long amount = i < missingCents ? Math.addExact(share.floor(), 1L) : share.floor();
            if (amount > 0L) {
                adjusted.put(share.categoryId(), amount);
            }
        }

        List<Long> sortedIds = new ArrayList<>(adjusted.keySet());
        sortedIds.sort(Comparator.naturalOrder());
        Map<Long, Long> result = new LinkedHashMap<>();
        for (Long id : sortedIds) {
            result.put(id, adjusted.get(id));
        }
        return result;
    }

    private record CategoryShare(Long categoryId, long floor, BigInteger remainder) {
    }
}
