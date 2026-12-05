package com.financas.card;

import org.springframework.stereotype.Component;

@Component
public class CardPurchaseCreditCardUsagePort implements CreditCardUsagePort {

    private final CardPurchaseRepository cardPurchaseRepository;
    private final InvoiceRepository invoiceRepository;

    public CardPurchaseCreditCardUsagePort(
            CardPurchaseRepository cardPurchaseRepository,
            InvoiceRepository invoiceRepository) {
        this.cardPurchaseRepository = cardPurchaseRepository;
        this.invoiceRepository = invoiceRepository;
    }

    @Override
    public boolean hasHistory(Long userId, Long creditCardId) {
        return cardPurchaseRepository.existsByUserIdAndCreditCardId(userId, creditCardId)
                || invoiceRepository.existsByUserIdAndCreditCardId(userId, creditCardId);
    }
}
