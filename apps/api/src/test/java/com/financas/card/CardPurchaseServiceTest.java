package com.financas.card;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.financas.category.CategoryRepository;
import com.financas.config.TimeZoneConfig;
import com.financas.exception.BusinessException;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CardPurchaseServiceTest {

    @Mock
    private CreditCardRepository cardRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CardPurchaseRepository purchaseRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private InstallmentRepository installmentRepository;

    @Mock
    private InvoicePaymentLookupPort paymentLookupPort;

    private CardPurchaseService purchaseService;
    private Clock fixedClock;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(Instant.parse("2027-03-10T15:00:00Z"), TimeZoneConfig.APP_ZONE_ID);
        purchaseService = new CardPurchaseService(
                cardRepository,
                categoryRepository,
                purchaseRepository,
                invoiceRepository,
                installmentRepository,
                paymentLookupPort,
                fixedClock
        );
    }

    @Test
    void rn09BlocksUpdateWhenAnyLinkedInvoiceHasPayment() throws Exception {
        CreditCard card = createCard(10L, 1L);
        CardPurchase purchase = createPurchase(99L, 1L, 10L);
        Installment inst1 = new Installment(99L, 200L, 1, 3334L);
        Installment inst2 = new Installment(99L, 201L, 2, 3333L);

        when(cardRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(card));
        when(purchaseRepository.findByIdAndUserIdAndCreditCardId(99L, 1L, 10L)).thenReturn(Optional.of(purchase));
        when(installmentRepository.findAllByCardPurchaseIdOrderByInstallmentNumberAsc(99L))
                .thenReturn(List.of(inst1, inst2));
        when(paymentLookupPort.hasAnyPayment(200L)).thenReturn(true);

        UpdateCardPurchaseRequest updateReq = new UpdateCardPurchaseRequest(
                5L, "Alterado", 9000L, 3, LocalDate.of(2027, 3, 10)
        );

        assertThatThrownBy(() -> purchaseService.update(1L, 10L, 99L, updateReq))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Não é possível editar ou excluir uma compra que possui parcela em fatura com pagamento registrado.");

        verify(installmentRepository, never()).deleteAllByCardPurchaseId(99L);
    }

    @Test
    void rn09BlocksDeleteWhenAnyLinkedInvoiceHasPayment() throws Exception {
        CreditCard card = createCard(10L, 1L);
        CardPurchase purchase = createPurchase(99L, 1L, 10L);
        Installment inst1 = new Installment(99L, 200L, 1, 5000L);

        when(cardRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(card));
        when(purchaseRepository.findByIdAndUserIdAndCreditCardId(99L, 1L, 10L)).thenReturn(Optional.of(purchase));
        when(installmentRepository.findAllByCardPurchaseIdOrderByInstallmentNumberAsc(99L))
                .thenReturn(List.of(inst1));
        when(paymentLookupPort.hasAnyPayment(200L)).thenReturn(true);

        assertThatThrownBy(() -> purchaseService.delete(1L, 10L, 99L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Não é possível editar ou excluir uma compra que possui parcela em fatura com pagamento registrado.");

        verify(purchaseRepository, never()).delete(purchase);
    }

    private CreditCard createCard(Long id, Long userId) throws Exception {
        CreditCard card = new CreditCard(userId, "Nubank", 500000L, 10, 17, OffsetDateTime.now(fixedClock));
        Field idField = CreditCard.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(card, id);
        return card;
    }

    private CardPurchase createPurchase(Long id, Long userId, Long cardId) throws Exception {
        CardPurchase purchase = new CardPurchase(
                userId, cardId, 5L, "Compra", 10000L, 3, LocalDate.of(2027, 3, 10), OffsetDateTime.now(fixedClock)
        );
        Field idField = CardPurchase.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(purchase, id);
        return purchase;
    }
}
