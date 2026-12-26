package com.financas.card;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvoicePaymentRepository extends JpaRepository<InvoicePayment, Long> {

    Optional<InvoicePayment> findByIdAndUserIdAndInvoiceId(Long id, Long userId, Long invoiceId);

    List<InvoicePayment> findAllByUserIdAndInvoiceIdOrderByPaymentDateAscIdAsc(Long userId, Long invoiceId);

    List<InvoicePayment> findAllByUserIdAndPaymentDateBetweenOrderByPaymentDateAscIdAsc(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );

    boolean existsByUserIdAndAccountId(Long userId, Long accountId);

    @Query("""
            SELECT COALESCE(SUM(p.amountCents), 0)
            FROM InvoicePayment p
            WHERE p.invoiceId = :invoiceId
            """)
    long sumAmountCentsByInvoiceId(@Param("invoiceId") Long invoiceId);

    @Query("""
            SELECT COALESCE(SUM(p.amountCents), 0)
            FROM InvoicePayment p
            JOIN Invoice inv ON inv.id = p.invoiceId
            WHERE p.userId = :userId
              AND inv.creditCardId = :creditCardId
            """)
    long sumAmountCentsByUserIdAndCreditCardId(
            @Param("userId") Long userId,
            @Param("creditCardId") Long creditCardId
    );

    @Query("""
            SELECT COALESCE(SUM(p.amountCents), 0)
            FROM InvoicePayment p
            WHERE p.userId = :userId
              AND p.accountId = :accountId
            """)
    long sumAmountCentsByUserIdAndAccountId(
            @Param("userId") Long userId,
            @Param("accountId") Long accountId
    );

    @Query("""
            SELECT COALESCE(SUM(p.amountCents), 0)
            FROM InvoicePayment p
            WHERE p.userId = :userId
              AND p.paymentDate >= :startDate
              AND p.paymentDate <= :endDate
            """)
    long sumAmountCentsByUserIdAndPaymentDateBetween(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
