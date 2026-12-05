package com.financas.account;

import org.springframework.stereotype.Component;

@Component
public class NoOpAccountMovementPort implements AccountMovementPort {

    @Override
    public long getNetMovementsCents(Long userId, Long accountId) {
        return 0L;
    }

    @Override
    public boolean hasMovements(Long userId, Long accountId) {
        return false;
    }
}
