package com.financas.card;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditCardRepository extends JpaRepository<CreditCard, Long> {

    List<CreditCard> findAllByUserIdOrderByCreatedAtAsc(Long userId);

    List<CreditCard> findAllByUserIdAndArchivedAtIsNullOrderByCreatedAtAsc(Long userId);

    Optional<CreditCard> findByIdAndUserId(Long id, Long userId);
}
