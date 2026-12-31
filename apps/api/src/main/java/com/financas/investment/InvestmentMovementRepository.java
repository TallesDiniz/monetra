package com.financas.investment;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvestmentMovementRepository extends JpaRepository<InvestmentMovement, Long> {

    List<InvestmentMovement> findAllByUserIdAndInvestmentIdOrderByMovementDateDescIdDesc(
            Long userId,
            Long investmentId
    );

    long countByInvestmentId(Long investmentId);

    void deleteAllByInvestmentId(Long investmentId);
}
