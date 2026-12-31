package com.financas.account;

import com.financas.exception.BusinessException;
import com.financas.exception.ResourceNotFoundException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final List<AccountMovementPort> movementPorts;
    private final Clock clock;

    public AccountService(
            AccountRepository accountRepository,
            List<AccountMovementPort> movementPorts,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.movementPorts = movementPorts;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> list(Long userId, boolean includeArchived) {
        List<Account> accounts = includeArchived
                ? accountRepository.findAllByUserIdOrderByCreatedAtAsc(userId)
                : accountRepository.findAllByUserIdAndArchivedAtIsNullOrderByCreatedAtAsc(userId);

        return accounts.stream()
                .map(account -> toResponse(userId, account))
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse findById(Long userId, Long accountId) {
        Account account = getOwnedAccount(userId, accountId);
        return toResponse(userId, account);
    }

    @Transactional
    public AccountResponse create(Long userId, CreateAccountRequest request) {
        long initialBalanceCents = request.initialBalanceCents() != null
                ? request.initialBalanceCents()
                : 0L;

        Account account = new Account(
                userId,
                request.name().trim(),
                initialBalanceCents,
                OffsetDateTime.now(clock)
        );
        Account saved = accountRepository.save(account);
        return AccountResponse.from(saved, saved.getInitialBalanceCents());
    }

    @Transactional
    public AccountResponse rename(Long userId, Long accountId, UpdateAccountRequest request) {
        Account account = getOwnedAccount(userId, accountId);
        account.setName(request.name().trim());
        Account saved = accountRepository.save(account);
        return toResponse(userId, saved);
    }

    @Transactional
    public AccountResponse archive(Long userId, Long accountId) {
        Account account = getOwnedAccount(userId, accountId);
        if (account.getArchivedAt() != null) {
            throw new BusinessException("Esta conta já está arquivada.");
        }
        account.setArchivedAt(OffsetDateTime.now(clock));
        Account saved = accountRepository.save(account);
        return toResponse(userId, saved);
    }

    @Transactional
    public AccountResponse unarchive(Long userId, Long accountId) {
        Account account = getOwnedAccount(userId, accountId);
        if (account.getArchivedAt() == null) {
            throw new BusinessException("Esta conta já está ativa.");
        }
        account.setArchivedAt(null);
        Account saved = accountRepository.save(account);
        return toResponse(userId, saved);
    }

    @Transactional
    public void delete(Long userId, Long accountId) {
        Account account = getOwnedAccount(userId, accountId);
        boolean hasMovements = movementPorts.stream()
                .anyMatch(port -> port.hasMovements(userId, account.getId()));
        if (hasMovements) {
            throw new BusinessException(
                    "Esta conta possui movimentações e não pode ser excluída. Arquive-a para preservar o histórico."
            );
        }
        accountRepository.delete(account);
    }

    private Account getOwnedAccount(Long userId, Long accountId) {
        return accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
    }

    private AccountResponse toResponse(Long userId, Account account) {
        long netMovementsCents = 0L;
        for (AccountMovementPort port : movementPorts) {
            netMovementsCents = Math.addExact(netMovementsCents, port.getNetMovementsCents(userId, account.getId()));
        }
        long currentBalanceCents = Math.addExact(account.getInitialBalanceCents(), netMovementsCents);
        return AccountResponse.from(account, currentBalanceCents);
    }
}
