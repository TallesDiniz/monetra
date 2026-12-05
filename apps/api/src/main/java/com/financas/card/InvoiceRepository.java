package com.financas.card;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    Optional<Invoice> findByCreditCardIdAndYearMonth(Long creditCardId, String yearMonth);

    Optional<Invoice> findByIdAndUserId(Long id, Long userId);

    List<Invoice> findAllByUserIdAndCreditCardIdOrderByYearMonthAsc(Long userId, Long creditCardId);

    List<Invoice> findAllByUserIdOrderByYearMonthAsc(Long userId);

    boolean existsByUserIdAndCreditCardId(Long userId, Long creditCardId);
}
