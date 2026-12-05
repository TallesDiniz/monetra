package com.financas.card;

import com.financas.category.CategoryUsagePort;
import org.springframework.stereotype.Component;

@Component
public class CardPurchaseCategoryUsagePort implements CategoryUsagePort {

    private final CardPurchaseRepository cardPurchaseRepository;

    public CardPurchaseCategoryUsagePort(CardPurchaseRepository cardPurchaseRepository) {
        this.cardPurchaseRepository = cardPurchaseRepository;
    }

    @Override
    public boolean hasHistory(Long userId, Long categoryId) {
        return cardPurchaseRepository.existsByUserIdAndCategoryId(userId, categoryId);
    }
}
