package com.financas.category;

/**
 * Port for checking whether a category has linked financial history
 * (transactions, card purchases, or invoice payment allocations).
 */
public interface CategoryUsagePort {

    boolean hasHistory(Long userId, Long categoryId);
}
