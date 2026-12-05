package com.financas.card;

import com.financas.exception.BusinessException;
import com.financas.exception.ResourceNotFoundException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreditCardService {

    private final CreditCardRepository cardRepository;
    private final CreditCardUsagePort usagePort;
    private final Clock clock;

    public CreditCardService(
            CreditCardRepository cardRepository,
            CreditCardUsagePort usagePort,
            Clock clock) {
        this.cardRepository = cardRepository;
        this.usagePort = usagePort;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CreditCardResponse> list(Long userId, boolean includeArchived) {
        List<CreditCard> cards = includeArchived
                ? cardRepository.findAllByUserIdOrderByCreatedAtAsc(userId)
                : cardRepository.findAllByUserIdAndArchivedAtIsNullOrderByCreatedAtAsc(userId);
        return cards.stream().map(CreditCardResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CreditCardResponse findById(Long userId, Long cardId) {
        return CreditCardResponse.from(getOwnedCard(userId, cardId));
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
        return CreditCardResponse.from(cardRepository.save(card));
    }

    @Transactional
    public CreditCardResponse update(Long userId, Long cardId, UpdateCreditCardRequest request) {
        CreditCard card = getOwnedCard(userId, cardId);
        card.setName(request.name().trim());
        card.setLimitCents(request.limitCents());
        card.setClosingDay(request.closingDay());
        card.setDueDay(request.dueDay());
        return CreditCardResponse.from(cardRepository.save(card));
    }

    @Transactional
    public CreditCardResponse archive(Long userId, Long cardId) {
        CreditCard card = getOwnedCard(userId, cardId);
        if (card.getArchivedAt() != null) {
            throw new BusinessException("Este cartão já está arquivado.");
        }
        card.setArchivedAt(OffsetDateTime.now(clock));
        return CreditCardResponse.from(cardRepository.save(card));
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

    private CreditCard getOwnedCard(Long userId, Long cardId) {
        return cardRepository.findByIdAndUserId(cardId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cartão de crédito não encontrado."));
    }
}
