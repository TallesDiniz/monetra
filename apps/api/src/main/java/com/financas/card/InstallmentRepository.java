package com.financas.card;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InstallmentRepository extends JpaRepository<Installment, Long> {

    Optional<Installment> findByIdAndCardPurchaseId(Long id, Long cardPurchaseId);

    List<Installment> findAllByCardPurchaseIdOrderByInstallmentNumberAsc(Long cardPurchaseId);

    List<Installment> findAllByInvoiceIdOrderByIdAsc(Long invoiceId);

    void deleteAllByCardPurchaseId(Long cardPurchaseId);

    @Query("""
            SELECT COALESCE(SUM(i.amountCents), 0)
            FROM Installment i
            WHERE i.invoiceId = :invoiceId
            """)
    long sumAmountCentsByInvoiceId(@Param("invoiceId") Long invoiceId);

    @Query("""
            SELECT COALESCE(SUM(i.amountCents), 0)
            FROM Installment i
            JOIN Invoice inv ON inv.id = i.invoiceId
            WHERE inv.userId = :userId
              AND inv.creditCardId = :creditCardId
            """)
    long sumTotalAmountCentsByUserIdAndCreditCardId(
            @Param("userId") Long userId,
            @Param("creditCardId") Long creditCardId
    );
}
