package com.financas.card;

import com.financas.exception.BusinessException;
import com.financas.exception.ResourceNotFoundException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreditCardService {

    private final CreditCardRepository cardRepository;
    private final CreditCardUsagePort usagePort;
    private final InstallmentRepository installmentRepository;
    private final InvoicePaymentLookupPort paymentLookupPort;
    private final Clock clock;

    public CreditCardService(
            CreditCardRepository cardRepository,
            CreditCardUsagePort usagePort,
            InstallmentRepository installmentRepository,
            InvoicePaymentLookupPort paymentLookupPort,
            Clock clock) {
        this.cardRepository = cardRepository;
        this.usagePort = usagePort;
        this.installmentRepository = installmentRepository;
        this.paymentLookupPort = paymentLookupPort;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CreditCardResponse> list(Long userId, boolean includeArchived) {
        List<CreditCard> cards = includeArchived
                ? cardRepository.findAllByUserIdOrderByCreatedAtAsc(userId)
                : cardRepository.findAllByUserIdAndArchivedAtIsNullOrderByCreatedAtAsc(userId);
        return cards.stream().map(card -> toResponse(userId, card)).toList();
    }

    @Transactional(readOnly = true)
    public CreditCardResponse findById(Long userId, Long cardId) {
        return toResponse(userId, getOwnedCard(userId, cardId));
    }

    @Transactional
    public CreditCardResponse create(Long userId, CreateCreditCardRequest request) {
        CreditCard card = new CreditCard(
                userId,
                request.name().trim(),
                request.limitCents(),
                request.closingDay(),
                request.dueDay(),
                OffsetDateTime.now(clock)
        );
        card.setBankCode(normalizeBankCode(request.bankCode()));
        return CreditCardResponse.from(cardRepository.save(card), 0L);
    }

    @Transactional
    public CreditCardResponse update(Long userId, Long cardId, UpdateCreditCardRequest request) {
        CreditCard card = getOwnedCard(userId, cardId);
        card.setName(request.name().trim());
        card.setBankCode(normalizeBankCode(request.bankCode()));
        card.setLimitCents(request.limitCents());
        card.setClosingDay(request.closingDay());
        card.setDueDay(request.dueDay());
        return toResponse(userId, cardRepository.save(card));
    }

    @Transactional
    public CreditCardResponse archive(Long userId, Long cardId) {
        CreditCard card = getOwnedCard(userId, cardId);
        if (card.getArchivedAt() != null) {
            throw new BusinessException("Este cartão já está arquivado.");
        }
        card.setArchivedAt(OffsetDateTime.now(clock));
        return toResponse(userId, cardRepository.save(card));
    }

    @Transactional
    public void delete(Long userId, Long cardId) {
        CreditCard card = getOwnedCard(userId, cardId);
        if (usagePort.hasHistory(userId, card.getId())) {
            throw new BusinessException(
                    "Este cartão possui compras ou faturas registradas e não pode ser excluído. Arquive-o para preservar o histórico."
            );
        }
        cardRepository.delete(card);
    }

    private CreditCardResponse toResponse(Long userId, CreditCard card) {
        long totalBilledCents = installmentRepository.sumTotalAmountCentsByUserIdAndCreditCardId(userId, card.getId());
        long totalPaidCents = paymentLookupPort.getTotalPaidCentsForCard(userId, card.getId());
        long usedLimitCents = Math.max(0L, totalBilledCents - totalPaidCents);
        return CreditCardResponse.from(card, usedLimitCents);
    }

    private String normalizeBankCode(String raw) {
        if (raw == null || raw.isBlank()) {
            return "OTHER";
        }
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    private CreditCard getOwnedCard(Long userId, Long cardId) {
        return cardRepository.findByIdAndUserId(cardId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cartão de crédito não encontrado."));
    }
}
