package com.financas.transaction;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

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

    @Query("""
            SELECT t FROM Transaction t
            WHERE t.userId = :userId
              AND (:startDate IS NULL OR t.date >= :startDate)
              AND (:endDate IS NULL OR t.date <= :endDate)
              AND (:type IS NULL OR t.type = :type)
              AND (:accountId IS NULL OR t.accountId = :accountId)
              AND (:categoryId IS NULL OR t.categoryId = :categoryId)
            ORDER BY t.date DESC, t.id DESC
            """)
    List<Transaction> findFiltered(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("type") TransactionType type,
            @Param("accountId") Long accountId,
            @Param("categoryId") Long categoryId
    );
}
