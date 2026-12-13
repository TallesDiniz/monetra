package com.financas.card;

import com.financas.category.Category;
import com.financas.category.CategoryRepository;
import com.financas.category.CategoryType;
import com.financas.exception.BusinessException;
import com.financas.exception.ResourceNotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CardPurchaseService {

    private static final String LIMIT_WARNING_MESSAGE =
            "Atenção: o limite configurado deste cartão foi ultrapassado.";

    private final CreditCardRepository cardRepository;
    private final CategoryRepository categoryRepository;
    private final CardPurchaseRepository purchaseRepository;
    private final InvoiceRepository invoiceRepository;
    private final InstallmentRepository installmentRepository;
    private final InvoicePaymentLookupPort paymentLookupPort;
    private final Clock clock;

    public CardPurchaseService(
            CreditCardRepository cardRepository,
            CategoryRepository categoryRepository,
            CardPurchaseRepository purchaseRepository,
            InvoiceRepository invoiceRepository,
            InstallmentRepository installmentRepository,
            InvoicePaymentLookupPort paymentLookupPort,
            Clock clock) {
        this.cardRepository = cardRepository;
        this.categoryRepository = categoryRepository;
        this.purchaseRepository = purchaseRepository;
        this.invoiceRepository = invoiceRepository;
        this.installmentRepository = installmentRepository;
        this.paymentLookupPort = paymentLookupPort;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public CardPurchaseResponse findById(Long userId, Long cardId, Long purchaseId) {
        CreditCard card = getOwnedCard(userId, cardId);
        CardPurchase purchase = getOwnedPurchase(userId, cardId, purchaseId);

        String categoryName = categoryRepository.findByIdAndUserId(purchase.getCategoryId(), userId)
                .map(Category::getName)
                .orElse("");

        List<Installment> installments =
                installmentRepository.findAllByCardPurchaseIdOrderByInstallmentNumberAsc(purchase.getId());
        List<Long> invoiceIds = installments.stream()
                .map(Installment::getInvoiceId)
                .distinct()
                .toList();
        Map<Long, String> yearMonthsByInvoiceId = invoiceRepository.findAllById(invoiceIds).stream()
                .collect(Collectors.toMap(Invoice::getId, Invoice::getYearMonth));

        List<InstallmentSummaryResponse> summaries = installments.stream()
                .map(item -> new InstallmentSummaryResponse(
                        item.getId(),
                        item.getInstallmentNumber(),
                        item.getInvoiceId(),
                        yearMonthsByInvoiceId.getOrDefault(item.getInvoiceId(), ""),
                        item.getAmountCents()
                ))
                .toList();

        return buildResponse(userId, card, purchase, categoryName, summaries);
    }

    @Transactional
    public CardPurchaseResponse create(Long userId, Long cardId, CreateCardPurchaseRequest request) {
        CreditCard card = getOwnedCard(userId, cardId);
        if (card.getArchivedAt() != null) {
            throw new BusinessException("Não é possível lançar compras em um cartão arquivado.");
        }

        Category category = validateExpenseCategory(userId, request.categoryId(), null);

        CardPurchase purchase = purchaseRepository.save(new CardPurchase(
                userId,
                card.getId(),
                category.getId(),
                request.description().trim(),
                request.totalAmountCents(),
                request.installmentCount(),
                request.purchaseDate(),
                OffsetDateTime.now(clock)
        ));

        List<InstallmentSummaryResponse> installments = generateInstallments(
                userId,
                card,
                purchase,
                request.purchaseDate(),
                request.totalAmountCents(),
                request.installmentCount()
        );

        return buildResponse(userId, card, purchase, category.getName(), installments);
    }

    @Transactional
    public CardPurchaseResponse update(
            Long userId,
            Long cardId,
            Long purchaseId,
            UpdateCardPurchaseRequest request) {
        CreditCard card = getOwnedCard(userId, cardId);
        CardPurchase purchase = getOwnedPurchase(userId, cardId, purchaseId);

        ensureNoLinkedInvoiceHasPayment(purchase.getId());

        Category category = validateExpenseCategory(userId, request.categoryId(), purchase.getCategoryId());

        purchase.setCategoryId(category.getId());
        purchase.setDescription(request.description().trim());
        purchase.setTotalAmountCents(request.totalAmountCents());
        purchase.setInstallmentCount(request.installmentCount());
        purchase.setPurchaseDate(request.purchaseDate());
        purchaseRepository.save(purchase);

        installmentRepository.deleteAllByCardPurchaseId(purchase.getId());
        installmentRepository.flush();

        List<InstallmentSummaryResponse> installments = generateInstallments(
                userId,
                card,
                purchase,
                request.purchaseDate(),
                request.totalAmountCents(),
                request.installmentCount()
        );

        return buildResponse(userId, card, purchase, category.getName(), installments);
    }

    @Transactional
    public void delete(Long userId, Long cardId, Long purchaseId) {
        getOwnedCard(userId, cardId);
        CardPurchase purchase = getOwnedPurchase(userId, cardId, purchaseId);
        ensureNoLinkedInvoiceHasPayment(purchase.getId());

        installmentRepository.deleteAllByCardPurchaseId(purchase.getId());
        purchaseRepository.delete(purchase);
    }

    @Transactional
    public void deleteInstallment(Long userId, Long cardId, Long purchaseId, Long installmentId) {
        getOwnedCard(userId, cardId);
        CardPurchase purchase = getOwnedPurchase(userId, cardId, purchaseId);
        Installment target = installmentRepository.findByIdAndCardPurchaseId(installmentId, purchase.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Parcela não encontrada."));

        if (paymentLookupPort.hasAnyPayment(target.getInvoiceId())) {
            throw new BusinessException(
                    "Não é possível excluir uma parcela de uma fatura que já possui pagamento registrado."
            );
        }

        installmentRepository.delete(target);
        installmentRepository.flush();

        List<Installment> remaining =
                installmentRepository.findAllByCardPurchaseIdOrderByInstallmentNumberAsc(purchase.getId());
        if (remaining.isEmpty()) {
            purchaseRepository.delete(purchase);
            return;
        }

        long remainingTotalCents = 0L;
        for (int index = 0; index < remaining.size(); index++) {
            Installment item = remaining.get(index);
            item.setInstallmentNumber(index + 1);
            remainingTotalCents = Math.addExact(remainingTotalCents, item.getAmountCents());
        }
        installmentRepository.saveAll(remaining);

        purchase.setTotalAmountCents(remainingTotalCents);
        purchase.setInstallmentCount(remaining.size());
        purchaseRepository.save(purchase);
    }

    private List<InstallmentSummaryResponse> generateInstallments(
            Long userId,
            CreditCard card,
            CardPurchase purchase,
            LocalDate purchaseDate,
            long totalAmountCents,
            int installmentCount) {

        YearMonth firstInvoiceMonth = CardBillingCalculator.resolveFirstInvoiceMonth(
                purchaseDate,
                card.getClosingDay()
        );
        List<Long> installmentAmounts = CardBillingCalculator.splitInstallments(
                totalAmountCents,
                installmentCount
        );

        List<InstallmentSummaryResponse> summaries = new ArrayList<>(installmentCount);
        for (int index = 0; index < installmentCount; index++) {
            YearMonth invoiceMonth = firstInvoiceMonth.plusMonths(index);
            Invoice invoice = getOrCreateInvoice(userId, card, invoiceMonth);

            // RN09: do not allow adding/modifying installments in an invoice that already has payments
            if (paymentLookupPort.hasAnyPayment(invoice.getId())) {
                throw new BusinessException(
                        "Não é possível lançar ou alterar parcela na fatura "
                                + invoice.getYearMonth()
                                + " porque ela já possui pagamento registrado."
                );
            }

            Installment saved = installmentRepository.save(new Installment(
                    purchase.getId(),
                    invoice.getId(),
                    index + 1,
                    installmentAmounts.get(index)
            ));

            summaries.add(new InstallmentSummaryResponse(
                    saved.getId(),
                    saved.getInstallmentNumber(),
                    invoice.getId(),
                    invoice.getYearMonth(),
                    saved.getAmountCents()
            ));
        }

        return summaries;
    }

    private Invoice getOrCreateInvoice(Long userId, CreditCard card, YearMonth invoiceMonth) {
        String ymKey = invoiceMonth.toString();
        return invoiceRepository.findByCreditCardIdAndYearMonth(card.getId(), ymKey)
                .orElseGet(() -> invoiceRepository.save(new Invoice(
                        userId,
                        card.getId(),
                        ymKey,
                        CardBillingCalculator.resolveClosingDate(invoiceMonth, card.getClosingDay()),
                        CardBillingCalculator.resolveDueDate(invoiceMonth, card.getClosingDay(), card.getDueDay())
                )));
    }

    private void ensureNoLinkedInvoiceHasPayment(Long purchaseId) {
        List<Installment> existing = installmentRepository.findAllByCardPurchaseIdOrderByInstallmentNumberAsc(purchaseId);
        for (Installment installment : existing) {
            if (paymentLookupPort.hasAnyPayment(installment.getInvoiceId())) {
                throw new BusinessException(
                        "Não é possível editar ou excluir uma compra que possui parcela em fatura com pagamento registrado."
                );
            }
        }
    }

    private CardPurchaseResponse buildResponse(
            Long userId,
            CreditCard card,
            CardPurchase purchase,
            String categoryName,
            List<InstallmentSummaryResponse> installments) {
        long totalBilledCents = installmentRepository.sumTotalAmountCentsByUserIdAndCreditCardId(userId, card.getId());
        long totalPaidCents = paymentLookupPort.getTotalPaidCentsForCard(userId, card.getId());
        long usedLimitCents = Math.max(0L, totalBilledCents - totalPaidCents);
        boolean limitExceeded = usedLimitCents > card.getLimitCents();

        return new CardPurchaseResponse(
                purchase.getId(),
                card.getId(),
                purchase.getCategoryId(),
                categoryName,
                purchase.getDescription(),
                purchase.getTotalAmountCents(),
                purchase.getInstallmentCount(),
                purchase.getPurchaseDate(),
                limitExceeded,
                limitExceeded ? LIMIT_WARNING_MESSAGE : null,
                installments,
                purchase.getCreatedAt()
        );
    }

    private CreditCard getOwnedCard(Long userId, Long cardId) {
        return cardRepository.findByIdAndUserId(cardId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cartão de crédito não encontrado."));
    }

    private CardPurchase getOwnedPurchase(Long userId, Long cardId, Long purchaseId) {
        return purchaseRepository.findByIdAndUserIdAndCreditCardId(purchaseId, userId, cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Compra no cartão não encontrada."));
    }

    private Category validateExpenseCategory(Long userId, Long categoryId, Long currentCategoryId) {
        Category category = categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada."));
        if (category.getType() != CategoryType.EXPENSE) {
            throw new BusinessException("Compras no cartão devem utilizar uma categoria de despesa.");
        }
        if (category.getArchivedAt() != null && !category.getId().equals(currentCategoryId)) {
            throw new BusinessException("Não é possível utilizar uma categoria arquivada.");
        }
        return category;
    }
}
