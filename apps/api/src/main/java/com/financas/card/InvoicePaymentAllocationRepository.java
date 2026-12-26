package com.financas.card;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvoicePaymentAllocationRepository extends JpaRepository<InvoicePaymentAllocation, Long> {

    List<InvoicePaymentAllocation> findAllByInvoicePaymentIdOrderByCategoryIdAsc(Long invoicePaymentId);

    List<InvoicePaymentAllocation> findAllByInvoicePaymentIdInOrderByCategoryIdAsc(Collection<Long> invoicePaymentIds);

    void deleteAllByInvoicePaymentId(Long invoicePaymentId);

    void deleteAllByInvoicePaymentIdIn(Collection<Long> invoicePaymentIds);

    @Query("""
            SELECT a
            FROM InvoicePaymentAllocation a
            JOIN InvoicePayment p ON p.id = a.invoicePaymentId
            WHERE p.invoiceId = :invoiceId
            """)
    List<InvoicePaymentAllocation> findAllByInvoiceId(@Param("invoiceId") Long invoiceId);

    @Query("""
            SELECT a
            FROM InvoicePaymentAllocation a
            JOIN InvoicePayment p ON p.id = a.invoicePaymentId
            WHERE p.userId = :userId
              AND p.paymentDate >= :startDate
              AND p.paymentDate <= :endDate
            """)
    List<InvoicePaymentAllocation> findAllByUserIdAndPaymentDateBetween(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
