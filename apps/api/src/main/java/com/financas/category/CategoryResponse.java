package com.financas.category;

import java.time.OffsetDateTime;

public record CategoryResponse(
        Long id,
        String name,
        CategoryType type,
        boolean archived,
        OffsetDateTime archivedAt,
        OffsetDateTime createdAt
) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getType(),
                category.getArchivedAt() != null,
                category.getArchivedAt(),
                category.getCreatedAt()
        );
    }
}
