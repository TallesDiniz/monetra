package com.financas.analytics;

import com.financas.card.OpenInvoiceSummaryResponse;
import com.financas.transaction.TransactionResponse;
import java.util.List;

public record HomeSummaryResponse(
        AnalyticsPeriod period,
        int year,
        Integer month,
        long totalBalanceCents,
        long periodIncomeCents,
        long periodExpenseCents,
        int expenseRatioPercent,
        long totalOpenInvoicesCents,
        List<OpenInvoiceSummaryResponse> openInvoices,
        List<TransactionResponse> recentTransactions
) {
}
