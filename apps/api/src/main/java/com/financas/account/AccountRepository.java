package com.financas.account;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {

    List<Account> findAllByUserIdOrderByCreatedAtAsc(Long userId);

    List<Account> findAllByUserIdAndArchivedAtIsNullOrderByCreatedAtAsc(Long userId);

    Optional<Account> findByIdAndUserId(Long id, Long userId);
}
