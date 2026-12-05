package com.financas.transaction;

import com.financas.account.Account;
import com.financas.account.AccountRepository;
import com.financas.category.Category;
import com.financas.category.CategoryRepository;
import com.financas.category.CategoryType;
import com.financas.exception.BusinessException;
import com.financas.exception.ResourceNotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final Clock clock;

    public TransactionService(
            TransactionRepository transactionRepository,
            AccountRepository accountRepository,
            CategoryRepository categoryRepository,
            Clock clock) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> list(
            Long userId,
            Integer year,
            Integer month,
            TransactionType type,
            Long accountId,
            Long categoryId) {

        LocalDate startDate = null;
        LocalDate endDate = null;

        if (month != null && year == null) {
            throw new BusinessException("Informe o ano ao filtrar por mês.");
        }
        if (month != null && (month < 1 || month > 12)) {
            throw new BusinessException("O mês deve estar entre 1 e 12.");
        }

        if (year != null && month != null) {
            YearMonth ym = YearMonth.of(year, month);
            startDate = ym.atDay(1);
            endDate = ym.atEndOfMonth();
        } else if (year != null) {
            startDate = LocalDate.of(year, 1, 1);
            endDate = LocalDate.of(year, 12, 31);
        }

        List<Transaction> transactions = transactionRepository.findFiltered(
                userId,
                startDate,
                endDate,
                type,
                accountId,
                categoryId
        );

        if (transactions.isEmpty()) {
            return List.of();
        }

        Map<Long, String> accountNames = accountRepository.findAllByUserIdOrderByCreatedAtAsc(userId)
                .stream()
                .collect(Collectors.toMap(Account::getId, Account::getName));

        Map<Long, String> categoryNames = categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId)
                .stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        return transactions.stream()
                .map(tx -> TransactionResponse.from(
                        tx,
                        accountNames.getOrDefault(tx.getAccountId(), ""),
                        categoryNames.getOrDefault(tx.getCategoryId(), "")
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public TransactionResponse findById(Long userId, Long transactionId) {
        Transaction transaction = getOwnedTransaction(userId, transactionId);
        Account account = getOwnedAccount(userId, transaction.getAccountId());
        Category category = getOwnedCategory(userId, transaction.getCategoryId());
        return TransactionResponse.from(transaction, account.getName(), category.getName());
    }

    @Transactional
    public TransactionResponse create(Long userId, CreateTransactionRequest request) {
        Account account = getOwnedAccount(userId, request.accountId());
        if (account.getArchivedAt() != null) {
            throw new BusinessException("Não é possível lançar transações em uma conta arquivada.");
        }

        Category category = getOwnedCategory(userId, request.categoryId());
        if (category.getArchivedAt() != null) {
            throw new BusinessException("Não é possível utilizar uma categoria arquivada.");
        }

        validateTypeCompatibility(request.type(), category.getType());

        Transaction transaction = new Transaction(
                userId,
                account.getId(),
                category.getId(),
                request.type(),
                request.description().trim(),
                request.amountCents(),
                request.date(),
                OffsetDateTime.now(clock)
        );
        Transaction saved = transactionRepository.save(transaction);
        return TransactionResponse.from(saved, account.getName(), category.getName());
    }

    @Transactional
    public TransactionResponse update(Long userId, Long transactionId, UpdateTransactionRequest request) {
        Transaction transaction = getOwnedTransaction(userId, transactionId);

        Account account = getOwnedAccount(userId, request.accountId());
        if (account.getArchivedAt() != null && !account.getId().equals(transaction.getAccountId())) {
            throw new BusinessException("Não é possível mover a transação para uma conta arquivada.");
        }

        Category category = getOwnedCategory(userId, request.categoryId());
        if (category.getArchivedAt() != null && !category.getId().equals(transaction.getCategoryId())) {
            throw new BusinessException("Não é possível utilizar uma categoria arquivada.");
        }

        validateTypeCompatibility(request.type(), category.getType());

        transaction.setType(request.type());
        transaction.setAccountId(account.getId());
        transaction.setCategoryId(category.getId());
        transaction.setDescription(request.description().trim());
        transaction.setAmountCents(request.amountCents());
        transaction.setDate(request.date());

        Transaction saved = transactionRepository.save(transaction);
        return TransactionResponse.from(saved, account.getName(), category.getName());
    }

    @Transactional
    public void delete(Long userId, Long transactionId) {
        Transaction transaction = getOwnedTransaction(userId, transactionId);
        transactionRepository.delete(transaction);
    }

    private Transaction getOwnedTransaction(Long userId, Long transactionId) {
        return transactionRepository.findByIdAndUserId(transactionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transação não encontrada."));
    }

    private Account getOwnedAccount(Long userId, Long accountId) {
        return accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
    }

    private Category getOwnedCategory(Long userId, Long categoryId) {
        return categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada."));
    }

    private void validateTypeCompatibility(TransactionType transactionType, CategoryType categoryType) {
        boolean compatible = (transactionType == TransactionType.INCOME && categoryType == CategoryType.INCOME)
                || (transactionType == TransactionType.EXPENSE && categoryType == CategoryType.EXPENSE);
        if (!compatible) {
            throw new BusinessException("A categoria selecionada não é compatível com o tipo da transação.");
        }
    }
}
