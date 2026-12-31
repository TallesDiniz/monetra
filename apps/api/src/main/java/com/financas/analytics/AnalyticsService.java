package com.financas.analytics;

import com.financas.account.Account;
import com.financas.account.AccountRepository;
import com.financas.account.AccountResponse;
import com.financas.account.AccountService;
import com.financas.card.InvoicePayment;
import com.financas.card.InvoicePaymentAllocation;
import com.financas.card.InvoicePaymentAllocationRepository;
import com.financas.card.InvoicePaymentRepository;
import com.financas.card.InvoiceService;
import com.financas.card.OpenInvoiceSummaryResponse;
import com.financas.category.Category;
import com.financas.category.CategoryRepository;
import com.financas.common.PercentageCalculator;
import com.financas.exception.BusinessException;
import com.financas.transaction.Transaction;
import com.financas.transaction.TransactionRepository;
import com.financas.transaction.TransactionResponse;
import com.financas.transaction.TransactionType;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    private static final int RECENT_TRANSACTIONS_LIMIT = 10;
    private static final String[] MONTH_LABELS_PT_BR = {
            "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
            "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    };

    private final AccountService accountService;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final InvoicePaymentRepository invoicePaymentRepository;
    private final InvoicePaymentAllocationRepository invoicePaymentAllocationRepository;
    private final InvoiceService invoiceService;

    public AnalyticsService(
            AccountService accountService,
            AccountRepository accountRepository,
            CategoryRepository categoryRepository,
            TransactionRepository transactionRepository,
            InvoicePaymentRepository invoicePaymentRepository,
            InvoicePaymentAllocationRepository invoicePaymentAllocationRepository,
            InvoiceService invoiceService) {
        this.accountService = accountService;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.invoicePaymentRepository = invoicePaymentRepository;
        this.invoicePaymentAllocationRepository = invoicePaymentAllocationRepository;
        this.invoiceService = invoiceService;
    }

    @Transactional(readOnly = true)
    public HomeSummaryResponse getHomeSummary(
            Long userId,
            AnalyticsPeriod period,
            int year,
            Integer month) {

        DateRange range = resolveDateRange(period, year, month);

        // Consolidated balance across active accounts (RN02: card purchases do not reduce balance)
        List<AccountResponse> activeAccounts = accountService.list(userId, false);
        long totalBalanceCents = 0L;
        for (AccountResponse acc : activeAccounts) {
            totalBalanceCents = Math.addExact(totalBalanceCents, acc.currentBalanceCents());
        }

        // Period income (account transactions)
        long periodIncomeCents = transactionRepository.sumAmountCentsByUserIdAndTypeAndDateBetween(
                userId,
                TransactionType.INCOME,
                range.startDate(),
                range.endDate()
        );

        // Period expense = account expense transactions + invoice payments by payment_date (RN03)
        long accountExpenseCents = transactionRepository.sumAmountCentsByUserIdAndTypeAndDateBetween(
                userId,
                TransactionType.EXPENSE,
                range.startDate(),
                range.endDate()
        );
        long paidInvoicesExpenseCents = invoicePaymentRepository.sumAmountCentsByUserIdAndPaymentDateBetween(
                userId,
                range.startDate(),
                range.endDate()
        );
        long periodExpenseCents = Math.addExact(accountExpenseCents, paidInvoicesExpenseCents);

        int expenseRatioPercent = calculateExpenseRatioPercent(periodIncomeCents, periodExpenseCents);

        // Open invoices separated from balance and period totals (RF16 / RN02)
        List<OpenInvoiceSummaryResponse> openInvoices = invoiceService.listOpenInvoices(userId);
        long totalOpenInvoicesCents = 0L;
        for (OpenInvoiceSummaryResponse openInvoice : openInvoices) {
            totalOpenInvoicesCents = Math.addExact(totalOpenInvoicesCents, openInvoice.remainingAmountCents());
        }

        // Recent transactions in the selected period
        List<Transaction> periodTransactions = transactionRepository.findFiltered(
                userId,
                range.startDate(),
                range.endDate(),
                null,
                null,
                null
        );

        Map<Long, String> accountNames = accountRepository.findAllByUserIdOrderByCreatedAtAsc(userId)
                .stream()
                .collect(Collectors.toMap(Account::getId, Account::getName));
        Map<Long, String> categoryNames = categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId)
                .stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        List<TransactionResponse> recentTransactions = periodTransactions.stream()
                .limit(RECENT_TRANSACTIONS_LIMIT)
                .map(tx -> TransactionResponse.from(
                        tx,
                        accountNames.getOrDefault(tx.getAccountId(), ""),
                        categoryNames.getOrDefault(tx.getCategoryId(), "")
                ))
                .toList();

        return new HomeSummaryResponse(
                period,
                year,
                period == AnalyticsPeriod.MONTH ? month : null,
                totalBalanceCents,
                periodIncomeCents,
                periodExpenseCents,
                expenseRatioPercent,
                totalOpenInvoicesCents,
                openInvoices,
                recentTransactions
        );
    }

    @Transactional(readOnly = true)
    public BalanceAnalyticsResponse getBalance(
            Long userId,
            AnalyticsPeriod period,
            int year,
            Integer month) {

        DateRange range = resolveDateRange(period, year, month);

        List<Transaction> transactions = transactionRepository.findFiltered(
                userId,
                range.startDate(),
                range.endDate(),
                null,
                null,
                null
        );
        List<InvoicePayment> invoicePayments = invoicePaymentRepository
                .findAllByUserIdAndPaymentDateBetweenOrderByPaymentDateAscIdAsc(
                        userId,
                        range.startDate(),
                        range.endDate()
                );

        int bucketCount;
        String[] labels;
        if (period == AnalyticsPeriod.YEAR) {
            bucketCount = 12;
            labels = MONTH_LABELS_PT_BR;
        } else {
            int daysInMonth = range.endDate().getDayOfMonth();
            bucketCount = daysInMonth > 28 ? 5 : 4;
            labels = new String[bucketCount];
            for (int i = 0; i < bucketCount; i++) {
                labels[i] = "Sem " + (i + 1);
            }
        }

        long[] incomeBuckets = new long[bucketCount];
        long[] expenseBuckets = new long[bucketCount];
        long totalIncomeCents = 0L;
        long totalExpenseCents = 0L;

        for (Transaction tx : transactions) {
            int index = resolveBucketIndex(period, tx.getDate(), bucketCount);
            if (tx.getType() == TransactionType.INCOME) {
                incomeBuckets[index] = Math.addExact(incomeBuckets[index], tx.getAmountCents());
                totalIncomeCents = Math.addExact(totalIncomeCents, tx.getAmountCents());
            } else {
                expenseBuckets[index] = Math.addExact(expenseBuckets[index], tx.getAmountCents());
                totalExpenseCents = Math.addExact(totalExpenseCents, tx.getAmountCents());
            }
        }

        // RN03: credit card expenses enter charts on the invoice payment date
        for (InvoicePayment payment : invoicePayments) {
            int index = resolveBucketIndex(period, payment.getPaymentDate(), bucketCount);
            expenseBuckets[index] = Math.addExact(expenseBuckets[index], payment.getAmountCents());
            totalExpenseCents = Math.addExact(totalExpenseCents, payment.getAmountCents());
        }

        List<BalanceBucketResponse> buckets = new ArrayList<>(bucketCount);
        for (int i = 0; i < bucketCount; i++) {
            buckets.add(new BalanceBucketResponse(labels[i], incomeBuckets[i], expenseBuckets[i]));
        }

        long netBalanceCents = Math.subtractExact(totalIncomeCents, totalExpenseCents);

        return new BalanceAnalyticsResponse(
                period,
                year,
                period == AnalyticsPeriod.MONTH ? month : null,
                totalIncomeCents,
                totalExpenseCents,
                netBalanceCents,
                buckets
        );
    }

    @Transactional(readOnly = true)
    public CategoryAnalyticsResponse getByCategory(
            Long userId,
            AnalyticsPeriod period,
            int year,
            Integer month,
            TransactionType type) {

        DateRange range = resolveDateRange(period, year, month);
        DateRange previousRange = resolvePreviousDateRange(period, year, month);
        TransactionType effectiveType = type != null ? type : TransactionType.EXPENSE;

        Map<Long, Long> totalsByCategory = aggregateByCategory(userId, range, effectiveType);
        Map<Long, Long> previousTotalsByCategory = aggregateByCategory(userId, previousRange, effectiveType);

        long totalAmountCents = totalsByCategory.values().stream().mapToLong(Long::longValue).sum();
        long previousTotalAmountCents = previousTotalsByCategory.values().stream().mapToLong(Long::longValue).sum();
        long deltaAmountCents = Math.subtractExact(totalAmountCents, previousTotalAmountCents);
        Integer deltaPercentage = calculateDeltaPercent(totalAmountCents, previousTotalAmountCents);

        Map<Long, String> categoryNames = categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId)
                .stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        List<Map.Entry<Long, Long>> sortedEntries = totalsByCategory.entrySet().stream()
                .sorted(Comparator.comparingLong(Map.Entry<Long, Long>::getValue).reversed()
                        .thenComparing(e -> categoryNames.getOrDefault(e.getKey(), "")))
                .toList();

        List<Integer> distributedPercentages = PercentageCalculator.distributePercentages(
                sortedEntries.stream().map(Map.Entry::getValue).toList()
        );
        Map<Long, Integer> shareByCategoryId = new HashMap<>();
        List<CategoryBreakdownItemResponse> items = new ArrayList<>(sortedEntries.size());
        for (int i = 0; i < sortedEntries.size(); i++) {
            Map.Entry<Long, Long> entry = sortedEntries.get(i);
            long currentVal = entry.getValue();
            long previousVal = previousTotalsByCategory.getOrDefault(entry.getKey(), 0L);
            int sharePercent = distributedPercentages.get(i);
            shareByCategoryId.put(entry.getKey(), sharePercent);
            items.add(new CategoryBreakdownItemResponse(
                    entry.getKey(),
                    categoryNames.getOrDefault(entry.getKey(), ""),
                    currentVal,
                    sharePercent,
                    previousVal,
                    Math.subtractExact(currentVal, previousVal),
                    calculateDeltaPercent(currentVal, previousVal)
            ));
        }

        Set<Long> allCategoryIds = new HashSet<>(totalsByCategory.keySet());
        allCategoryIds.addAll(previousTotalsByCategory.keySet());

        List<CategoryBreakdownItemResponse> categoryChanges = allCategoryIds.stream()
                .map(categoryId -> {
                    long currentVal = totalsByCategory.getOrDefault(categoryId, 0L);
                    long previousVal = previousTotalsByCategory.getOrDefault(categoryId, 0L);
                    return new CategoryBreakdownItemResponse(
                            categoryId,
                            categoryNames.getOrDefault(categoryId, ""),
                            currentVal,
                            shareByCategoryId.getOrDefault(categoryId, 0),
                            previousVal,
                            Math.subtractExact(currentVal, previousVal),
                            calculateDeltaPercent(currentVal, previousVal)
                    );
                })
                .filter(item -> item.deltaAmountCents() != 0L)
                .sorted(Comparator.comparingLong((CategoryBreakdownItemResponse item) -> Math.abs(item.deltaAmountCents()))
                        .reversed()
                        .thenComparing(CategoryBreakdownItemResponse::categoryName))
                .limit(5)
                .toList();

        return new CategoryAnalyticsResponse(
                period,
                year,
                period == AnalyticsPeriod.MONTH ? month : null,
                effectiveType,
                totalAmountCents,
                previousTotalAmountCents,
                deltaAmountCents,
                deltaPercentage,
                items,
                categoryChanges
        );
    }

    private Map<Long, Long> aggregateByCategory(
            Long userId,
            DateRange range,
            TransactionType effectiveType) {
        Map<Long, Long> totalsByCategory = new HashMap<>();

        List<Transaction> transactions = transactionRepository.findFiltered(
                userId,
                range.startDate(),
                range.endDate(),
                effectiveType,
                null,
                null
        );
        for (Transaction tx : transactions) {
            totalsByCategory.merge(tx.getCategoryId(), tx.getAmountCents(), Math::addExact);
        }

        // RN03 + RN08: include proportional invoice payment allocations by payment date for EXPENSE
        if (effectiveType == TransactionType.EXPENSE) {
            List<InvoicePaymentAllocation> allocations = invoicePaymentAllocationRepository
                    .findAllByUserIdAndPaymentDateBetween(
                            userId,
                            range.startDate(),
                            range.endDate()
                    );
            for (InvoicePaymentAllocation allocation : allocations) {
                totalsByCategory.merge(
                        allocation.getCategoryId(),
                        allocation.getAmountCents(),
                        Math::addExact
                );
            }
        }

        return totalsByCategory;
    }

    private DateRange resolvePreviousDateRange(AnalyticsPeriod period, int year, Integer month) {
        if (period == AnalyticsPeriod.MONTH) {
            YearMonth previousYm = YearMonth.of(year, month).minusMonths(1);
            return new DateRange(previousYm.atDay(1), previousYm.atEndOfMonth());
        }
        int previousYear = year - 1;
        return new DateRange(LocalDate.of(previousYear, 1, 1), LocalDate.of(previousYear, 12, 31));
    }

    private static Integer calculateDeltaPercent(long currentCents, long previousCents) {
        if (previousCents <= 0L) {
            return null;
        }
        long diff = Math.subtractExact(currentCents, previousCents);
        return BigInteger.valueOf(diff)
                .multiply(BigInteger.valueOf(100))
                .divide(BigInteger.valueOf(previousCents))
                .intValueExact();
    }

    private int resolveBucketIndex(AnalyticsPeriod period, LocalDate date, int bucketCount) {
        if (period == AnalyticsPeriod.YEAR) {
            return date.getMonthValue() - 1;
        }
        int weekIndex = (date.getDayOfMonth() - 1) / 7;
        return Math.min(weekIndex, bucketCount - 1);
    }

    private static int calculateSharePercent(long partCents, long totalCents) {
        if (partCents <= 0L || totalCents <= 0L) {
            return 0;
        }
        return BigInteger.valueOf(partCents)
                .multiply(BigInteger.valueOf(100))
                .divide(BigInteger.valueOf(totalCents))
                .intValueExact();
    }

    private DateRange resolveDateRange(AnalyticsPeriod period, int year, Integer month) {
        if (year < 2000 || year > 2100) {
            throw new BusinessException("Ano inválido.");
        }
        if (period == AnalyticsPeriod.MONTH) {
            if (month == null || month < 1 || month > 12) {
                throw new BusinessException("Informe um mês válido entre 1 e 12.");
            }
            YearMonth ym = YearMonth.of(year, month);
            return new DateRange(ym.atDay(1), ym.atEndOfMonth());
        }
        return new DateRange(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }

    static int calculateExpenseRatioPercent(long incomeCents, long expenseCents) {
        if (expenseCents <= 0L) {
            return 0;
        }
        if (incomeCents <= 0L) {
            return 100;
        }
        BigInteger ratio = BigInteger.valueOf(expenseCents)
                .multiply(BigInteger.valueOf(100))
                .divide(BigInteger.valueOf(incomeCents));
        if (ratio.compareTo(BigInteger.valueOf(100)) >= 0) {
            return 100;
        }
        return ratio.intValueExact();
    }

    private record DateRange(LocalDate startDate, LocalDate endDate) {
    }
}
