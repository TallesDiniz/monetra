package com.financas.card;

import org.springframework.stereotype.Component;

@Component
public class NoOpCreditCardUsagePort implements CreditCardUsagePort {

    @Override
    public boolean hasHistory(Long userId, Long creditCardId) {
        return false;
    }
}
