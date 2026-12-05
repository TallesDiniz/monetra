package com.financas.category;

import org.springframework.stereotype.Component;

@Component
public class NoOpCategoryUsagePort implements CategoryUsagePort {

    @Override
    public boolean hasHistory(Long userId, Long categoryId) {
        return false;
    }
}
