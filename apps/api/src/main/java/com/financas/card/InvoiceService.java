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
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvoiceService {

    private final CreditCardRepository cardRepository;
    private final InvoiceRepository invoiceRepository;
    private final InstallmentRepository installmentRepository;
    private final CardPurchaseRepository purchaseRepository;
    private final CategoryRepository categoryRepository;
    private final InvoicePaymentLookupPort paymentLookupPort;
    private final InvoicePaymentService invoicePaymentService;
    private final Clock clock;

    public InvoiceService(
            CreditCardRepository cardRepository,
            InvoiceRepository invoiceRepository,
            InstallmentRepository installmentRepository,
            CardPurchaseRepository purchaseRepository,
            CategoryRepository categoryRepository,
            InvoicePaymentLookupPort paymentLookupPort,
            InvoicePaymentService invoicePaymentService,
            Clock clock) {
        this.cardRepository = cardRepository;
        this.invoiceRepository = invoiceRepository;
        this.installmentRepository = installmentRepository;
        this.purchaseRepository = purchaseRepository;
        this.categoryRepository = categoryRepository;
        this.paymentLookupPort = paymentLookupPort;
        this.invoicePaymentService = invoicePaymentService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public InvoiceDetailResponse getInvoice(Long userId, Long cardId, String yearMonthRaw) {
        YearMonth yearMonth = parseYearMonth(yearMonthRaw);
        CreditCard card = cardRepository.findByIdAndUserId(cardId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cartão de crédito não encontrado."));

        Optional<Invoice> invoiceOpt = invoiceRepository.findByCreditCardIdAndYearMonth(
                card.getId(),
                yearMonth.toString()
        );

        if (invoiceOpt.isEmpty()) {
            return new InvoiceDetailResponse(
                    null,
                    card.getId(),
                    card.getName(),
                    yearMonth.toString(),
                    CardBillingCalculator.resolveClosingDate(yearMonth, card.getClosingDay()),
                    CardBillingCalculator.resolveDueDate(yearMonth, card.getClosingDay(), card.getDueDay()),
                    0L,
                    0L,
                    0L,
                    InvoiceStatus.OPEN,
                    List.of()
            );
        }

        Invoice invoice = invoiceOpt.get();
        List<Installment> installments = installmentRepository.findAllByInvoiceIdOrderByIdAsc(invoice.getId());

        Map<Long, CardPurchase> purchasesById = purchaseRepository
                .findAllByUserIdAndCreditCardIdOrderByPurchaseDateDescIdDesc(userId, card.getId())
                .stream()
                .collect(Collectors.toMap(CardPurchase::getId, Function.identity()));

        Map<Long, String> categoryNames = categoryRepository
                .findAllByUserIdOrderByTypeAscNameAsc(userId)
                .stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        List<InvoiceItemResponse> items = new ArrayList<>(installments.size());
        long totalCents = 0L;
        for (Installment installment : installments) {
            CardPurchase purchase = purchasesById.get(installment.getCardPurchaseId());
            if (purchase == null) {
                continue;
            }
            totalCents = Math.addExact(totalCents, installment.getAmountCents());
            items.add(new InvoiceItemResponse(
                    installment.getId(),
                    purchase.getId(),
                    purchase.getDescription(),
                    purchase.getCategoryId(),
                    categoryNames.getOrDefault(purchase.getCategoryId(), ""),
                    purchase.getPurchaseDate(),
                    installment.getInstallmentNumber(),
                    purchase.getInstallmentCount(),
                    installment.getAmountCents()
            ));
        }

        long paidCents = paymentLookupPort.getTotalPaidCents(invoice.getId());
        long remainingCents = Math.max(0L, totalCents - paidCents);
        InvoiceStatus status = InvoiceStatus.calculate(
                totalCents,
                paidCents,
                invoice.getDueDate(),
                LocalDate.now(clock)
        );

        return new InvoiceDetailResponse(
                invoice.getId(),
                card.getId(),
                card.getName(),
                invoice.getYearMonth(),
                invoice.getClosingDate(),
                invoice.getDueDate(),
                totalCents,
                paidCents,
                remainingCents,
                status,
                items
        );
    }

    @Transactional(readOnly = true)
    public List<OpenInvoiceSummaryResponse> listOpenInvoices(Long userId) {
        List<Invoice> invoices = invoiceRepository.findAllByUserIdOrderByYearMonthAsc(userId);
        if (invoices.isEmpty()) {
            return List.of();
        }

        Map<Long, String> cardNames = cardRepository.findAllByUserIdOrderByCreatedAtAsc(userId)
                .stream()
                .collect(Collectors.toMap(CreditCard::getId, CreditCard::getName));

        LocalDate today = LocalDate.now(clock);
        List<OpenInvoiceSummaryResponse> result = new ArrayList<>();
        for (Invoice invoice : invoices) {
            long totalCents = installmentRepository.sumAmountCentsByInvoiceId(invoice.getId());
            if (totalCents <= 0L) {
                continue;
            }
            long paidCents = paymentLookupPort.getTotalPaidCents(invoice.getId());
            long remainingCents = Math.max(0L, totalCents - paidCents);
            InvoiceStatus status = InvoiceStatus.calculate(
                    totalCents,
                    paidCents,
                    invoice.getDueDate(),
                    today
            );
            if (status == InvoiceStatus.PAID) {
                continue;
            }
            result.add(new OpenInvoiceSummaryResponse(
                    invoice.getId(),
                    invoice.getCreditCardId(),
                    cardNames.getOrDefault(invoice.getCreditCardId(), ""),
                    invoice.getYearMonth(),
                    invoice.getClosingDate(),
                    invoice.getDueDate(),
                    totalCents,
                    paidCents,
                    remainingCents,
                    status
            ));
        }
        return result;
    }

    @Transactional
    public InvoiceDetailResponse updateInvoice(
            Long userId,
            Long cardId,
            String yearMonthRaw,
            UpdateInvoiceRequest request) {
        YearMonth yearMonth = parseYearMonth(yearMonthRaw);
        CreditCard card = cardRepository.findByIdAndUserId(cardId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cartão de crédito não encontrado."));

        Invoice invoice = invoiceRepository.findByCreditCardIdAndYearMonth(card.getId(), yearMonth.toString())
                .orElseGet(() -> invoiceRepository.save(new Invoice(
                        userId,
                        card.getId(),
                        yearMonth.toString(),
                        request.closingDate(),
                        request.dueDate()
                )));

        invoice.setClosingDate(request.closingDate());
        invoice.setDueDate(request.dueDate());
        invoiceRepository.save(invoice);

        long currentTotalCents = installmentRepository.sumAmountCentsByInvoiceId(invoice.getId());
        long paidCents = paymentLookupPort.getTotalPaidCents(invoice.getId());
        long targetTotalCents = request.totalAmountCents();

        if (targetTotalCents < paidCents) {
            throw new BusinessException(
                    "O valor total da fatura não pode ser menor que o valor já pago."
            );
        }

        long diffCents = targetTotalCents - currentTotalCents;
        if (diffCents != 0L) {
            Category othersCategory = resolveOthersExpenseCategory(userId);
            String description = diffCents < 0L ? "Estorno na fatura" : "Ajuste na fatura";
            CardPurchase adjustmentPurchase = purchaseRepository.save(new CardPurchase(
                    userId,
                    card.getId(),
                    othersCategory.getId(),
                    description,
                    diffCents,
                    1,
                    invoice.getClosingDate(),
                    OffsetDateTime.now(clock)
            ));
            installmentRepository.save(new Installment(
                    adjustmentPurchase.getId(),
                    invoice.getId(),
                    1,
                    diffCents
            ));
            installmentRepository.flush();

            if (paidCents > 0L) {
                invoicePaymentService.recalculateAllocationsForInvoice(userId, invoice);
            }
        }

        return getInvoice(userId, cardId, yearMonth.toString());
    }

    private Category resolveOthersExpenseCategory(Long userId) {
        List<Category> expenseCategories = categoryRepository
                .findAllByUserIdAndTypeOrderByNameAsc(userId, CategoryType.EXPENSE);

        return expenseCategories.stream()
                .filter(cat -> cat.getName() != null && cat.getName().trim().equalsIgnoreCase("Outros"))
                .findFirst()
                .orElseGet(() -> categoryRepository.save(new Category(
                        userId,
                        "Outros",
                        CategoryType.EXPENSE,
                        OffsetDateTime.now(clock)
                )));
    }

    private YearMonth parseYearMonth(String raw) {
        try {
            return YearMonth.parse(raw);
        } catch (DateTimeParseException ex) {
            throw new BusinessException("Competência inválida. Use o formato AAAA-MM.");
        }
    }
}
