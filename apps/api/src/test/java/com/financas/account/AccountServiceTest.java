package com.financas.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.financas.config.TimeZoneConfig;
import com.financas.exception.BusinessException;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountMovementPort movementPort;

    private AccountService accountService;
    private Clock fixedClock;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(Instant.parse("2027-03-10T15:00:00Z"), TimeZoneConfig.APP_ZONE_ID);
        accountService = new AccountService(accountRepository, List.of(movementPort), fixedClock);
    }

    @Test
    void calculatesCurrentBalanceFromInitialBalanceAndNetMovements() throws Exception {
        Account account = createAccountWithId(10L, 1L, "Nubank", 100000L);
        when(accountRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(account));
        when(movementPort.getNetMovementsCents(1L, 10L)).thenReturn(-25050L);

        AccountResponse response = accountService.findById(1L, 10L);

        assertThat(response.initialBalanceCents()).isEqualTo(100000L);
        assertThat(response.currentBalanceCents()).isEqualTo(74950L);
    }

    @Test
    void blocksPhysicalDeletionWhenAccountHasMovements() throws Exception {
        Account account = createAccountWithId(10L, 1L, "Carteira", 5000L);
        when(accountRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(account));
        when(movementPort.hasMovements(1L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> accountService.delete(1L, 10L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Esta conta possui movimentações e não pode ser excluída. Arquive-a para preservar o histórico.");

        verify(accountRepository, never()).delete(account);
    }

    @Test
    void allowsPhysicalDeletionWhenAccountHasNoMovements() throws Exception {
        Account account = createAccountWithId(10L, 1L, "Conta Nova", 0L);
        when(accountRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(account));
        when(movementPort.hasMovements(1L, 10L)).thenReturn(false);

        accountService.delete(1L, 10L);

        verify(accountRepository).delete(account);
    }

    @Test
    void rejectsArchivingAlreadyArchivedAccount() throws Exception {
        Account account = createAccountWithId(10L, 1L, "Antiga", 0L);
        account.setArchivedAt(OffsetDateTime.now(fixedClock));
        when(accountRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.archive(1L, 10L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Esta conta já está arquivada.");
    }

    private Account createAccountWithId(Long id, Long userId, String name, long initialBalanceCents) throws Exception {
        Account account = new Account(userId, name, initialBalanceCents, OffsetDateTime.now(fixedClock));
        Field idField = Account.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(account, id);
        return account;
    }
}
