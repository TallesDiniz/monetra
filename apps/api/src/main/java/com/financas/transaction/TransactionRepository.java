package com.financas.transaction;

import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository
        extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndAccountId(Long userId, Long accountId);

    boolean existsByUserIdAndCategoryId(Long userId, Long categoryId);

    @Query("""
            SELECT COALESCE(SUM(
                CASE WHEN t.type = com.financas.transaction.TransactionType.INCOME
                     THEN t.amountCents
                     ELSE -t.amountCents
                END
            ), 0)
            FROM Transaction t
            WHERE t.userId = :userId
              AND t.accountId = :accountId
            """)
    long sumNetAmountCentsByUserIdAndAccountId(
            @Param("userId") Long userId,
            @Param("accountId") Long accountId
    );

    @Query("""
            SELECT COALESCE(SUM(t.amountCents), 0)
            FROM Transaction t
            WHERE t.userId = :userId
              AND t.type = :type
              AND t.date >= :startDate
              AND t.date <= :endDate
            """)
    long sumAmountCentsByUserIdAndTypeAndDateBetween(
            @Param("userId") Long userId,
            @Param("type") TransactionType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    /**
     * Dynamically filters transactions using JPA Criteria Specifications so null optional
     * parameters are omitted instead of binding untyped NULLs (avoids PostgreSQL JDBC errors).
     */
    default List<Transaction> findFiltered(
            Long userId,
            LocalDate startDate,
            LocalDate endDate,
            TransactionType type,
            Long accountId,
            Long categoryId) {

        Specification<Transaction> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("userId"), userId));
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("date"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("date"), endDate));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (accountId != null) {
                predicates.add(cb.equal(root.get("accountId"), accountId));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return findAll(spec, Sort.by(Sort.Order.desc("date"), Sort.Order.desc("id")));
    }
}
