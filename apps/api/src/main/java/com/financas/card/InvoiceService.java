package com.financas.card;

import com.financas.category.Category;
import com.financas.category.CategoryRepository;
import com.financas.exception.BusinessException;
import com.financas.exception.ResourceNotFoundException;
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

    public InvoiceService(
            CreditCardRepository cardRepository,
            InvoiceRepository invoiceRepository,
            InstallmentRepository installmentRepository,
            CardPurchaseRepository purchaseRepository,
            CategoryRepository categoryRepository,
            InvoicePaymentLookupPort paymentLookupPort) {
        this.cardRepository = cardRepository;
        this.invoiceRepository = invoiceRepository;
        this.installmentRepository = installmentRepository;
        this.purchaseRepository = purchaseRepository;
        this.categoryRepository = categoryRepository;
        this.paymentLookupPort = paymentLookupPort;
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
        InvoiceStatus status = InvoiceStatus.calculate(totalCents, paidCents);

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

        List<OpenInvoiceSummaryResponse> result = new ArrayList<>();
        for (Invoice invoice : invoices) {
            long totalCents = installmentRepository.sumAmountCentsByInvoiceId(invoice.getId());
            if (totalCents <= 0L) {
                continue;
            }
            long paidCents = paymentLookupPort.getTotalPaidCents(invoice.getId());
            long remainingCents = Math.max(0L, totalCents - paidCents);
            InvoiceStatus status = InvoiceStatus.calculate(totalCents, paidCents);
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

    private YearMonth parseYearMonth(String raw) {
        try {
            return YearMonth.parse(raw);
        } catch (DateTimeParseException ex) {
            throw new BusinessException("Competência inválida. Use o formato AAAA-MM.");
        }
    }
}
