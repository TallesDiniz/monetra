package com.financas.analytics;

import com.financas.account.Account;
import com.financas.account.AccountRepository;
import com.financas.account.AccountResponse;
import com.financas.account.AccountService;
import com.financas.card.InvoicePaymentRepository;
import com.financas.card.InvoiceService;
import com.financas.card.OpenInvoiceSummaryResponse;
import com.financas.category.Category;
import com.financas.category.CategoryRepository;
import com.financas.exception.BusinessException;
import com.financas.transaction.Transaction;
import com.financas.transaction.TransactionRepository;
import com.financas.transaction.TransactionResponse;
import com.financas.transaction.TransactionType;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    private static final int RECENT_TRANSACTIONS_LIMIT = 10;

    private final AccountService accountService;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final InvoicePaymentRepository invoicePaymentRepository;
    private final InvoiceService invoiceService;

    public AnalyticsService(
            AccountService accountService,
            AccountRepository accountRepository,
            CategoryRepository categoryRepository,
            TransactionRepository transactionRepository,
            InvoicePaymentRepository invoicePaymentRepository,
            InvoiceService invoiceService) {
        this.accountService = accountService;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.invoicePaymentRepository = invoicePaymentRepository;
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
