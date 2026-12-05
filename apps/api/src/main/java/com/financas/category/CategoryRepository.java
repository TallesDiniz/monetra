package com.financas.category;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByUserIdOrderByTypeAscNameAsc(Long userId);

    List<Category> findAllByUserIdAndArchivedAtIsNullOrderByTypeAscNameAsc(Long userId);

    List<Category> findAllByUserIdAndTypeOrderByNameAsc(Long userId, CategoryType type);

    List<Category> findAllByUserIdAndTypeAndArchivedAtIsNullOrderByNameAsc(Long userId, CategoryType type);

    Optional<Category> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndTypeAndNormalizedName(Long userId, CategoryType type, String normalizedName);

    boolean existsByUserIdAndTypeAndNormalizedNameAndIdNot(
            Long userId,
            CategoryType type,
            String normalizedName,
            Long id
    );
}
