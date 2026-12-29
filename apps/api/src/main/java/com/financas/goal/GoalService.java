package com.financas.goal;

import com.financas.account.Account;
import com.financas.account.AccountRepository;
import com.financas.account.AccountResponse;
import com.financas.account.AccountService;
import com.financas.exception.BusinessException;
import com.financas.exception.ResourceNotFoundException;
import java.math.BigInteger;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final GoalItemRepository itemRepository;
    private final AccountRepository accountRepository;
    private final AccountService accountService;
    private final Clock clock;

    public GoalService(
            GoalRepository goalRepository,
            GoalItemRepository itemRepository,
            AccountRepository accountRepository,
            AccountService accountService,
            Clock clock) {
        this.goalRepository = goalRepository;
        this.itemRepository = itemRepository;
        this.accountRepository = accountRepository;
        this.accountService = accountService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> list(Long userId, boolean includeArchived) {
        List<Goal> goals = includeArchived
                ? goalRepository.findAllByUserIdOrderByCreatedAtDescIdDesc(userId)
                : goalRepository.findAllByUserIdAndArchivedAtIsNullOrderByCreatedAtDescIdDesc(userId);
        if (goals.isEmpty()) {
            return List.of();
        }

        List<Long> goalIds = goals.stream().map(Goal::getId).toList();
        Map<Long, List<GoalItem>> itemsByGoalId = itemRepository
                .findAllByGoalIdInOrderByDisplayOrderAscIdAsc(goalIds)
                .stream()
                .collect(Collectors.groupingBy(GoalItem::getGoalId));

        Map<Long, AccountResponse> accountsById = accountService.list(userId, true).stream()
                .collect(Collectors.toMap(AccountResponse::id, Function.identity()));

        return goals.stream()
                .map(goal -> toResponse(
                        goal,
                        itemsByGoalId.getOrDefault(goal.getId(), List.of()),
                        accountsById
                ))
                .toList();
    }

    @Transactional
    public GoalResponse create(Long userId, CreateGoalRequest request) {
        GoalType type = request.type();
        long targetCents = request.targetAmountCents() != null ? request.targetAmountCents() : 0L;
        long currentCents = request.currentAmountCents() != null ? request.currentAmountCents() : 0L;
        Long linkedAccountId = type == GoalType.FINANCIAL ? request.linkedAccountId() : null;

        if (type == GoalType.FINANCIAL && targetCents <= 0L) {
            throw new BusinessException("Metas financeiras precisam de um valor alvo maior que zero.");
        }
        if (linkedAccountId != null) {
            validateOwnedAccount(userId, linkedAccountId);
        }

        Goal saved = goalRepository.save(new Goal(
                userId,
                request.title().trim(),
                normalizeOptionalText(request.description()),
                type,
                request.priority() != null ? request.priority() : GoalPriority.ESSENTIAL,
                type == GoalType.FINANCIAL ? targetCents : 0L,
                type == GoalType.FINANCIAL && linkedAccountId == null ? currentCents : 0L,
                linkedAccountId,
                request.targetDate(),
                OffsetDateTime.now(clock)
        ));

        return buildSingleResponse(userId, saved);
    }

    @Transactional
    public GoalResponse update(Long userId, Long goalId, UpdateGoalRequest request) {
        Goal goal = getOwnedGoal(userId, goalId);
        goal.setTitle(request.title().trim());
        goal.setDescription(normalizeOptionalText(request.description()));
        if (request.priority() != null) {
            goal.setPriority(request.priority());
        }
        goal.setTargetDate(request.targetDate());

        if (goal.getType() == GoalType.FINANCIAL) {
            if (request.targetAmountCents() != null) {
                if (request.targetAmountCents() <= 0L) {
                    throw new BusinessException("Metas financeiras precisam de um valor alvo maior que zero.");
                }
                goal.setTargetAmountCents(request.targetAmountCents());
            }
            if (request.linkedAccountId() != null) {
                validateOwnedAccount(userId, request.linkedAccountId());
                goal.setLinkedAccountId(request.linkedAccountId());
            } else {
                goal.setLinkedAccountId(null);
                if (request.currentAmountCents() != null) {
                    goal.setCurrentAmountCents(request.currentAmountCents());
                }
            }
        }

        return buildSingleResponse(userId, goalRepository.save(goal));
    }

    @Transactional
    public GoalResponse contribute(Long userId, Long goalId, ContributeGoalRequest request) {
        Goal goal = getOwnedGoal(userId, goalId);
        if (goal.getType() != GoalType.FINANCIAL) {
            throw new BusinessException("Aportes manuais só podem ser registrados em metas financeiras.");
        }
        if (goal.getLinkedAccountId() != null) {
            throw new BusinessException("Esta meta acompanha automaticamente o saldo da conta vinculada.");
        }
        if (request.amountCents() == 0L) {
            throw new BusinessException("Informe um valor diferente de zero para o aporte.");
        }

        long updated = Math.max(0L, Math.addExact(goal.getCurrentAmountCents(), request.amountCents()));
        goal.setCurrentAmountCents(updated);
        return buildSingleResponse(userId, goalRepository.save(goal));
    }

    @Transactional
    public GoalResponse archive(Long userId, Long goalId) {
        Goal goal = getOwnedGoal(userId, goalId);
        if (goal.getArchivedAt() != null) {
            throw new BusinessException("Esta meta já está arquivada.");
        }
        goal.setArchivedAt(OffsetDateTime.now(clock));
        return buildSingleResponse(userId, goalRepository.save(goal));
    }

    @Transactional
    public void delete(Long userId, Long goalId) {
        Goal goal = getOwnedGoal(userId, goalId);
        itemRepository.deleteAllByGoalId(goal.getId());
        goalRepository.delete(goal);
    }

    @Transactional
    public GoalResponse addItem(Long userId, Long goalId, CreateGoalItemRequest request) {
        Goal goal = getOwnedGoal(userId, goalId);
        if (goal.getType() != GoalType.SHOPPING) {
            throw new BusinessException("Itens de compra só podem ser adicionados em metas de compras.");
        }

        List<GoalItem> existing = itemRepository.findAllByGoalIdOrderByDisplayOrderAscIdAsc(goal.getId());
        long cost = request.estimatedCostCents() != null ? request.estimatedCostCents() : 0L;
        itemRepository.save(new GoalItem(
                goal.getId(),
                request.title().trim(),
                cost,
                existing.size()
        ));

        return buildSingleResponse(userId, goal);
    }

    @Transactional
    public GoalResponse updateItem(
            Long userId,
            Long goalId,
            Long itemId,
            UpdateGoalItemRequest request) {
        Goal goal = getOwnedGoal(userId, goalId);
        GoalItem item = itemRepository.findByIdAndGoalId(itemId, goal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Item da meta não encontrado."));

        if (request.title() != null) {
            String trimmed = request.title().trim();
            if (trimmed.isEmpty()) {
                throw new BusinessException("O nome do item não pode ficar vazio.");
            }
            item.setTitle(trimmed);
        }
        if (request.estimatedCostCents() != null) {
            item.setEstimatedCostCents(request.estimatedCostCents());
        }
        if (request.purchased() != null) {
            item.setPurchased(request.purchased());
            item.setPurchasedAt(request.purchased() ? OffsetDateTime.now(clock) : null);
        }
        itemRepository.save(item);

        return buildSingleResponse(userId, goal);
    }

    @Transactional
    public GoalResponse deleteItem(Long userId, Long goalId, Long itemId) {
        Goal goal = getOwnedGoal(userId, goalId);
        GoalItem item = itemRepository.findByIdAndGoalId(itemId, goal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Item da meta não encontrado."));
        itemRepository.delete(item);
        itemRepository.flush();
        return buildSingleResponse(userId, goal);
    }

    private GoalResponse buildSingleResponse(Long userId, Goal goal) {
        List<GoalItem> items = itemRepository.findAllByGoalIdOrderByDisplayOrderAscIdAsc(goal.getId());
        Map<Long, AccountResponse> accountsById = accountService.list(userId, true).stream()
                .collect(Collectors.toMap(AccountResponse::id, Function.identity()));
        return toResponse(goal, items, accountsById);
    }

    private GoalResponse toResponse(
            Goal goal,
            List<GoalItem> items,
            Map<Long, AccountResponse> accountsById) {
        long targetCents;
        long currentCents;
        int progressPercent;
        boolean completed;
        String linkedAccountName = null;

        if (goal.getType() == GoalType.FINANCIAL) {
            targetCents = goal.getTargetAmountCents();
            if (goal.getLinkedAccountId() != null) {
                AccountResponse account = accountsById.get(goal.getLinkedAccountId());
                if (account != null) {
                    linkedAccountName = account.name();
                    currentCents = Math.max(0L, account.currentBalanceCents());
                } else {
                    currentCents = 0L;
                }
            } else {
                currentCents = goal.getCurrentAmountCents();
            }
            progressPercent = calculatePercent(currentCents, targetCents);
            completed = targetCents > 0L && currentCents >= targetCents;
        } else {
            long totalEstimated = 0L;
            long purchasedEstimated = 0L;
            int purchasedCount = 0;
            for (GoalItem item : items) {
                totalEstimated = Math.addExact(totalEstimated, item.getEstimatedCostCents());
                if (item.isPurchased()) {
                    purchasedEstimated = Math.addExact(purchasedEstimated, item.getEstimatedCostCents());
                    purchasedCount++;
                }
            }
            targetCents = totalEstimated;
            currentCents = purchasedEstimated;
            if (totalEstimated > 0L) {
                progressPercent = calculatePercent(purchasedEstimated, totalEstimated);
            } else {
                progressPercent = items.isEmpty() ? 0 : (purchasedCount * 100) / items.size();
            }
            completed = !items.isEmpty() && purchasedCount == items.size();
        }

        long remainingCents = Math.max(0L, targetCents - currentCents);

        return new GoalResponse(
                goal.getId(),
                goal.getTitle(),
                goal.getDescription(),
                goal.getType(),
                goal.getPriority(),
                targetCents,
                currentCents,
                remainingCents,
                progressPercent,
                completed,
                goal.getLinkedAccountId(),
                linkedAccountName,
                goal.getTargetDate(),
                goal.getArchivedAt() != null,
                items.stream().map(GoalItemResponse::from).toList(),
                goal.getCreatedAt()
        );
    }

    private int calculatePercent(long currentCents, long targetCents) {
        if (currentCents <= 0L || targetCents <= 0L) {
            return 0;
        }
        if (currentCents >= targetCents) {
            return 100;
        }
        return BigInteger.valueOf(currentCents)
                .multiply(BigInteger.valueOf(100))
                .divide(BigInteger.valueOf(targetCents))
                .intValueExact();
    }

    private Goal getOwnedGoal(Long userId, Long goalId) {
        return goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Meta não encontrada."));
    }

    private void validateOwnedAccount(Long userId, Long accountId) {
        Account account = accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
        if (account.getArchivedAt() != null) {
            throw new BusinessException("Não é possível vincular uma conta arquivada.");
        }
    }

    private String normalizeOptionalText(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }
}
