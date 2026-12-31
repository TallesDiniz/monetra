package com.financas.card;

import com.financas.account.Account;
import com.financas.account.AccountRepository;
import com.financas.category.Category;
import com.financas.category.CategoryRepository;
import com.financas.exception.BusinessException;
import com.financas.exception.ResourceNotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvoicePaymentService {

    private final InvoiceRepository invoiceRepository;
    private final InstallmentRepository installmentRepository;
    private final CardPurchaseRepository purchaseRepository;
    private final InvoicePaymentRepository paymentRepository;
    private final InvoicePaymentAllocationRepository allocationRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final Clock clock;

    public InvoicePaymentService(
            InvoiceRepository invoiceRepository,
            InstallmentRepository installmentRepository,
            CardPurchaseRepository purchaseRepository,
            InvoicePaymentRepository paymentRepository,
            InvoicePaymentAllocationRepository allocationRepository,
            AccountRepository accountRepository,
            CategoryRepository categoryRepository,
            Clock clock) {
        this.invoiceRepository = invoiceRepository;
        this.installmentRepository = installmentRepository;
        this.purchaseRepository = purchaseRepository;
        this.paymentRepository = paymentRepository;
        this.allocationRepository = allocationRepository;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.clock = clock;
    }

    @Transactional
    public InvoicePaymentResponse registerPayment(
            Long userId,
            Long invoiceId,
            CreateInvoicePaymentRequest request) {

        Invoice invoice = invoiceRepository.findByIdAndUserId(invoiceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura não encontrada."));

        Account account = accountRepository.findByIdAndUserId(request.accountId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));

        if (account.getArchivedAt() != null) {
            throw new BusinessException("Não é possível pagar fatura usando uma conta arquivada.");
        }

        Map<Long, Long> rawCategorySubtotals = computeRawCategorySubtotals(userId, invoice);
        long invoiceTotalCents = rawCategorySubtotals.values().stream().mapToLong(Long::longValue).sum();
        Map<Long, Long> categorySubtotalsCents =
                InvoiceAllocationCalculator.normalizeCategorySubtotals(rawCategorySubtotals);

        if (invoiceTotalCents <= 0L || categorySubtotalsCents.isEmpty()) {
            throw new BusinessException("Esta fatura não possui itens para pagamento.");
        }

        long previousPaidCents = paymentRepository.sumAmountCentsByInvoiceId(invoice.getId());
        long remainingBeforeCents = invoiceTotalCents - previousPaidCents;
        if (remainingBeforeCents <= 0L) {
            throw new BusinessException("Esta fatura já está totalmente paga.");
        }
        if (request.amountCents() > remainingBeforeCents) {
            throw new BusinessException("O valor do pagamento excede o saldo restante da fatura.");
        }

        Map<Long, Long> previousAllocationsByCategory = new HashMap<>();
        for (InvoicePaymentAllocation existing : allocationRepository.findAllByInvoiceId(invoice.getId())) {
            previousAllocationsByCategory.merge(
                    existing.getCategoryId(),
                    existing.getAmountCents(),
                    Math::addExact
            );
        }

        Map<Long, Long> newAllocations = InvoiceAllocationCalculator.calculateIncrementalAllocation(
                categorySubtotalsCents,
                previousPaidCents,
                request.amountCents(),
                previousAllocationsByCategory
        );

        InvoicePayment savedPayment = paymentRepository.save(new InvoicePayment(
                userId,
                invoice.getId(),
                account.getId(),
                request.amountCents(),
                request.paymentDate(),
                OffsetDateTime.now(clock)
        ));

        List<InvoicePaymentAllocation> entitiesToSave = new ArrayList<>(newAllocations.size());
        for (Map.Entry<Long, Long> entry : newAllocations.entrySet()) {
            entitiesToSave.add(new InvoicePaymentAllocation(
                    savedPayment.getId(),
                    entry.getKey(),
                    entry.getValue()
            ));
        }
        List<InvoicePaymentAllocation> savedAllocations = allocationRepository.saveAll(entitiesToSave);

        Map<Long, String> categoryNames = categoryRepository
                .findAllByUserIdOrderByTypeAscNameAsc(userId)
                .stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        long updatedPaidCents = Math.addExact(previousPaidCents, savedPayment.getAmountCents());
        long updatedRemainingCents = Math.max(0L, invoiceTotalCents - updatedPaidCents);
        InvoiceStatus updatedStatus = InvoiceStatus.calculate(
                invoiceTotalCents,
                updatedPaidCents,
                invoice.getDueDate(),
                LocalDate.now(clock)
        );

        List<InvoicePaymentAllocationResponse> allocationResponses = savedAllocations.stream()
                .map(a -> new InvoicePaymentAllocationResponse(
                        a.getCategoryId(),
                        categoryNames.getOrDefault(a.getCategoryId(), ""),
                        a.getAmountCents()
                ))
                .toList();

        return new InvoicePaymentResponse(
                savedPayment.getId(),
                savedPayment.getInvoiceId(),
                savedPayment.getAccountId(),
                account.getName(),
                savedPayment.getAmountCents(),
                savedPayment.getPaymentDate(),
                savedPayment.getCreatedAt(),
                invoiceTotalCents,
                updatedPaidCents,
                updatedRemainingCents,
                updatedStatus,
                allocationResponses
        );
    }

    @Transactional(readOnly = true)
    public List<InvoicePaymentResponse> listPayments(Long userId, Long invoiceId) {
        Invoice invoice = invoiceRepository.findByIdAndUserId(invoiceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura não encontrada."));

        List<InvoicePayment> payments = paymentRepository
                .findAllByUserIdAndInvoiceIdOrderByPaymentDateAscIdAsc(userId, invoice.getId());
        if (payments.isEmpty()) {
            return List.of();
        }

        long invoiceTotalCents = installmentRepository.sumAmountCentsByInvoiceId(invoice.getId());
        long totalPaidCents = payments.stream().mapToLong(InvoicePayment::getAmountCents).sum();
        long remainingCents = Math.max(0L, invoiceTotalCents - totalPaidCents);
        InvoiceStatus status = InvoiceStatus.calculate(
                invoiceTotalCents,
                totalPaidCents,
                invoice.getDueDate(),
                LocalDate.now(clock)
        );

        List<Long> paymentIds = payments.stream().map(InvoicePayment::getId).toList();
        Map<Long, List<InvoicePaymentAllocation>> allocationsByPaymentId = allocationRepository
                .findAllByInvoicePaymentIdInOrderByCategoryIdAsc(paymentIds)
                .stream()
                .collect(Collectors.groupingBy(InvoicePaymentAllocation::getInvoicePaymentId));

        Map<Long, String> accountNames = accountRepository.findAllByUserIdOrderByCreatedAtAsc(userId)
                .stream()
                .collect(Collectors.toMap(Account::getId, Account::getName));

        Map<Long, String> categoryNames = categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId)
                .stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        return payments.stream()
                .map(payment -> {
                    List<InvoicePaymentAllocationResponse> allocs = allocationsByPaymentId
                            .getOrDefault(payment.getId(), List.of())
                            .stream()
                            .map(a -> new InvoicePaymentAllocationResponse(
                                    a.getCategoryId(),
                                    categoryNames.getOrDefault(a.getCategoryId(), ""),
                                    a.getAmountCents()
                            ))
                            .toList();
                    return new InvoicePaymentResponse(
                            payment.getId(),
                            payment.getInvoiceId(),
                            payment.getAccountId(),
                            accountNames.getOrDefault(payment.getAccountId(), ""),
                            payment.getAmountCents(),
                            payment.getPaymentDate(),
                            payment.getCreatedAt(),
                            invoiceTotalCents,
                            totalPaidCents,
                            remainingCents,
                            status,
                            allocs
                    );
                })
                .toList();
    }

    @Transactional
    public InvoicePaymentResponse updatePayment(
            Long userId,
            Long invoiceId,
            Long paymentId,
            UpdateInvoicePaymentRequest request) {

        Invoice invoice = invoiceRepository.findByIdAndUserId(invoiceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura não encontrada."));

        InvoicePayment payment = paymentRepository.findByIdAndUserIdAndInvoiceId(paymentId, userId, invoice.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Pagamento de fatura não encontrado."));

        Account account = accountRepository.findByIdAndUserId(request.accountId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));

        if (account.getArchivedAt() != null && !account.getId().equals(payment.getAccountId())) {
            throw new BusinessException("Não é possível pagar fatura usando uma conta arquivada.");
        }

        long invoiceTotalCents = installmentRepository.sumAmountCentsByInvoiceId(invoice.getId());
        long otherPaymentsCents = paymentRepository.sumAmountCentsByInvoiceId(invoice.getId()) - payment.getAmountCents();
        if (Math.addExact(otherPaymentsCents, request.amountCents()) > invoiceTotalCents) {
            throw new BusinessException("O valor do pagamento excede o saldo restante da fatura.");
        }

        payment.setAccountId(account.getId());
        payment.setAmountCents(request.amountCents());
        payment.setPaymentDate(request.paymentDate());
        paymentRepository.save(payment);

        recalculateAllocationsForInvoice(userId, invoice);

        return listPayments(userId, invoice.getId()).stream()
                .filter(item -> item.id().equals(payment.getId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Pagamento de fatura não encontrado."));
    }

    @Transactional
    public void deletePayment(Long userId, Long invoiceId, Long paymentId) {
        Invoice invoice = invoiceRepository.findByIdAndUserId(invoiceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura não encontrada."));

        InvoicePayment payment = paymentRepository.findByIdAndUserIdAndInvoiceId(paymentId, userId, invoice.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Pagamento de fatura não encontrado."));

        allocationRepository.deleteAllByInvoicePaymentId(payment.getId());
        paymentRepository.delete(payment);
        paymentRepository.flush();

        recalculateAllocationsForInvoice(userId, invoice);
    }

    @Transactional
    void recalculateAllocationsForInvoice(Long userId, Invoice invoice) {
        List<InvoicePayment> payments = paymentRepository
                .findAllByUserIdAndInvoiceIdOrderByPaymentDateAscIdAsc(userId, invoice.getId());
        if (payments.isEmpty()) {
            return;
        }

        List<Long> paymentIds = payments.stream().map(InvoicePayment::getId).toList();
        allocationRepository.deleteAllByInvoicePaymentIdIn(paymentIds);
        allocationRepository.flush();

        Map<Long, Long> rawSubtotals = computeRawCategorySubtotals(userId, invoice);
        Map<Long, Long> categorySubtotalsCents =
                InvoiceAllocationCalculator.normalizeCategorySubtotals(rawSubtotals);
        if (categorySubtotalsCents.isEmpty()) {
            return;
        }

        long cumulativePaid = 0L;
        Map<Long, Long> cumulativeAllocations = new HashMap<>();
        List<InvoicePaymentAllocation> newEntities = new ArrayList<>();

        for (InvoicePayment payment : payments) {
            Map<Long, Long> incremental = InvoiceAllocationCalculator.calculateIncrementalAllocation(
                    categorySubtotalsCents,
                    cumulativePaid,
                    payment.getAmountCents(),
                    cumulativeAllocations
            );
            for (Map.Entry<Long, Long> entry : incremental.entrySet()) {
                newEntities.add(new InvoicePaymentAllocation(
                        payment.getId(),
                        entry.getKey(),
                        entry.getValue()
                ));
                cumulativeAllocations.merge(entry.getKey(), entry.getValue(), Math::addExact);
            }
            cumulativePaid = Math.addExact(cumulativePaid, payment.getAmountCents());
        }

        allocationRepository.saveAll(newEntities);
    }

    private Map<Long, Long> computeRawCategorySubtotals(Long userId, Invoice invoice) {
        List<Installment> installments = installmentRepository.findAllByInvoiceIdOrderByIdAsc(invoice.getId());
        if (installments.isEmpty()) {
            return Map.of();
        }

        Map<Long, CardPurchase> purchasesById = purchaseRepository
                .findAllByUserIdAndCreditCardIdOrderByPurchaseDateDescIdDesc(userId, invoice.getCreditCardId())
                .stream()
                .collect(Collectors.toMap(CardPurchase::getId, Function.identity()));

        Map<Long, Long> rawSubtotals = new LinkedHashMap<>();
        for (Installment installment : installments) {
            CardPurchase purchase = purchasesById.get(installment.getCardPurchaseId());
            if (purchase == null) {
                continue;
            }
            rawSubtotals.merge(purchase.getCategoryId(), installment.getAmountCents(), Math::addExact);
        }
        return rawSubtotals;
    }
}
