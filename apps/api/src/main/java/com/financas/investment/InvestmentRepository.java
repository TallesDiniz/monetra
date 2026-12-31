package com.financas.investment;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvestmentRepository extends JpaRepository<Investment, Long> {

    List<Investment> findAllByUserIdAndArchivedAtIsNullOrderByCurrentValueCentsDescIdDesc(Long userId);

    Optional<Investment> findByIdAndUserId(Long id, Long userId);
}
