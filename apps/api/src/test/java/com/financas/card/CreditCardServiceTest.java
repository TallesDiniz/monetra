package com.financas.card;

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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CreditCardServiceTest {

    @Mock
    private CreditCardRepository cardRepository;

    @Mock
    private CreditCardUsagePort usagePort;

    @Mock
    private InstallmentRepository installmentRepository;

    @Mock
    private InvoicePaymentLookupPort paymentLookupPort;

    private CreditCardService cardService;
    private Clock fixedClock;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(Instant.parse("2027-03-10T15:00:00Z"), TimeZoneConfig.APP_ZONE_ID);
        cardService = new CreditCardService(
                cardRepository,
                usagePort,
                installmentRepository,
                paymentLookupPort,
                fixedClock
        );
    }

    @Test
    void blocksPhysicalDeletionWhenCardHasHistory() throws Exception {
        CreditCard card = createCardWithId(30L, 1L, "Nubank", 500000L, 10, 17);
        when(cardRepository.findByIdAndUserId(30L, 1L)).thenReturn(Optional.of(card));
        when(usagePort.hasHistory(1L, 30L)).thenReturn(true);

        assertThatThrownBy(() -> cardService.delete(1L, 30L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Este cartão possui compras ou faturas registradas e não pode ser excluído. Arquive-o para preservar o histórico.");

        verify(cardRepository, never()).delete(card);
    }

    @Test
    void allowsPhysicalDeletionWhenCardHasNoHistory() throws Exception {
        CreditCard card = createCardWithId(30L, 1L, "Temporário", 100000L, 5, 12);
        when(cardRepository.findByIdAndUserId(30L, 1L)).thenReturn(Optional.of(card));
        when(usagePort.hasHistory(1L, 30L)).thenReturn(false);

        cardService.delete(1L, 30L);

        verify(cardRepository).delete(card);
    }

    @Test
    void rejectsArchivingAlreadyArchivedCard() throws Exception {
        CreditCard card = createCardWithId(30L, 1L, "Antigo", 100000L, 5, 12);
        card.setArchivedAt(OffsetDateTime.now(fixedClock));
        when(cardRepository.findByIdAndUserId(30L, 1L)).thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.archive(1L, 30L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Este cartão já está arquivado.");
    }

    @Test
    void calculatesUsedAndRemainingLimitIncludingExceededLimit() throws Exception {
        CreditCard card = createCardWithId(30L, 1L, "Nubank", 50000L, 10, 17);
        when(cardRepository.findByIdAndUserId(30L, 1L)).thenReturn(Optional.of(card));
        when(installmentRepository.sumTotalAmountCentsByUserIdAndCreditCardId(1L, 30L)).thenReturn(70000L);
        when(paymentLookupPort.getTotalPaidCentsForCard(1L, 30L)).thenReturn(15000L);

        CreditCardResponse response = cardService.findById(1L, 30L);

        assertThat(response.limitCents()).isEqualTo(50000L);
        assertThat(response.usedLimitCents()).isEqualTo(55000L);
        assertThat(response.remainingLimitCents()).isEqualTo(-5000L);
    }

    private CreditCard createCardWithId(
            Long id, Long userId, String name, long limitCents, int closingDay, int dueDay) throws Exception {
        CreditCard card = new CreditCard(userId, name, limitCents, closingDay, dueDay, OffsetDateTime.now(fixedClock));
        Field idField = CreditCard.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(card, id);
        return card;
    }
}
