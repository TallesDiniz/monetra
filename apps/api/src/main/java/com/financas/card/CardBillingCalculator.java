package com.financas.card;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure deterministic rules for RN04 (closing day with short months)
 * and RN05 (installment split with remainder on the first installment).
 */
public final class CardBillingCalculator {

    private CardBillingCalculator() {
    }

    public static YearMonth resolveFirstInvoiceMonth(LocalDate purchaseDate, int closingDay) {
        YearMonth purchaseMonth = YearMonth.from(purchaseDate);
        int effectiveClosingDay = Math.min(closingDay, purchaseMonth.lengthOfMonth());
        if (purchaseDate.getDayOfMonth() < effectiveClosingDay) {
            return purchaseMonth;
        }
        return purchaseMonth.plusMonths(1);
    }

    public static LocalDate resolveClosingDate(YearMonth invoiceMonth, int closingDay) {
        return invoiceMonth.atDay(Math.min(closingDay, invoiceMonth.lengthOfMonth()));
    }

    public static LocalDate resolveDueDate(YearMonth invoiceMonth, int closingDay, int dueDay) {
        YearMonth dueMonth = dueDay < closingDay ? invoiceMonth.plusMonths(1) : invoiceMonth;
        return dueMonth.atDay(Math.min(dueDay, dueMonth.lengthOfMonth()));
    }

    public static List<Long> splitInstallments(long totalAmountCents, int installmentCount) {
        if (totalAmountCents <= 0) {
            throw new IllegalArgumentException("O valor total deve ser maior que zero.");
        }
        if (installmentCount < 1) {
            throw new IllegalArgumentException("O número de parcelas deve ser pelo menos 1.");
        }

        long baseAmount = totalAmountCents / installmentCount;
        long remainder = totalAmountCents % installmentCount;

        List<Long> amounts = new ArrayList<>(installmentCount);
        amounts.add(baseAmount + remainder);
        for (int i = 1; i < installmentCount; i++) {
            amounts.add(baseAmount);
        }
        return amounts;
    }
}
