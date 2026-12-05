package com.financas.card;

public interface CreditCardUsagePort {

    boolean hasHistory(Long userId, Long creditCardId);
}
