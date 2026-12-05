package com.financas.card;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CardPurchaseRepository extends JpaRepository<CardPurchase, Long> {

    Optional<CardPurchase> findByIdAndUserIdAndCreditCardId(Long id, Long userId, Long creditCardId);

    List<CardPurchase> findAllByUserIdAndCreditCardIdOrderByPurchaseDateDescIdDesc(Long userId, Long creditCardId);

    boolean existsByUserIdAndCreditCardId(Long userId, Long creditCardId);

    boolean existsByUserIdAndCategoryId(Long userId, Long categoryId);
}
