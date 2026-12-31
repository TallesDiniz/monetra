package com.financas.investment;

import com.financas.common.PercentageCalculator;
import com.financas.exception.BusinessException;
import com.financas.exception.ResourceNotFoundException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvestmentService {

    private final InvestmentRepository investmentRepository;
    private final InvestmentMovementRepository movementRepository;
    private final BcbRatesClient bcbRatesClient;
    private final Clock clock;

    public InvestmentService(
            InvestmentRepository investmentRepository,
            InvestmentMovementRepository movementRepository,
            BcbRatesClient bcbRatesClient,
            Clock clock) {
        this.investmentRepository = investmentRepository;
        this.movementRepository = movementRepository;
        this.bcbRatesClient = bcbRatesClient;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public InvestmentPortfolioSummaryResponse getSummary(Long userId) {
        List<Investment> entities = investmentRepository
                .findAllByUserIdAndArchivedAtIsNullOrderByCurrentValueCentsDescIdDesc(userId);

        long totalInvested = 0L;
        long totalCurrent = 0L;
        Map<InvestmentClass, Long> valueByClass = new EnumMap<>(InvestmentClass.class);

        for (Investment inv : entities) {
            totalInvested = Math.addExact(totalInvested, inv.getInvestedAmountCents());
            totalCurrent = Math.addExact(totalCurrent, inv.getCurrentValueCents());
            if (inv.getCurrentValueCents() > 0L) {
                valueByClass.merge(inv.getAssetClass(), inv.getCurrentValueCents(), Math::addExact);
            }
        }

        long totalProfitLoss = Math.subtractExact(totalCurrent, totalInvested);
        Double totalProfitLossPercent = PercentageCalculator.calculateProfitPercent(totalProfitLoss, totalInvested);

        List<Map.Entry<InvestmentClass, Long>> sortedClasses = valueByClass.entrySet().stream()
                .sorted(Comparator.comparingLong(Map.Entry<InvestmentClass, Long>::getValue).reversed())
                .toList();
        List<Integer> allocationPercentages = PercentageCalculator.distributePercentages(
                sortedClasses.stream().map(Map.Entry::getValue).toList()
        );
        List<AssetAllocationItemResponse> allocation = new ArrayList<>(sortedClasses.size());
        for (int i = 0; i < sortedClasses.size(); i++) {
            Map.Entry<InvestmentClass, Long> entry = sortedClasses.get(i);
            allocation.add(new AssetAllocationItemResponse(
                    entry.getKey(),
                    entry.getKey().getLabelPtBr(),
                    entry.getValue(),
                    allocationPercentages.get(i)
            ));
        }

        List<InvestmentResponse> responses = entities.stream()
                .map(this::toResponse)
                .toList();

        return new InvestmentPortfolioSummaryResponse(
                totalInvested,
                totalCurrent,
                totalProfitLoss,
                totalProfitLossPercent,
                allocation,
                bcbRatesClient.getCurrentRates(),
                responses
        );
    }

    @Transactional
    public InvestmentResponse create(Long userId, CreateInvestmentRequest request) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        long invested = request.investedAmountCents();
        long current = request.currentValueCents() != null ? request.currentValueCents() : invested;

        Investment saved = investmentRepository.save(new Investment(
                userId,
                request.name().trim(),
                normalizeTicker(request.ticker()),
                request.assetClass(),
                normalizeOptionalText(request.institution()),
                invested,
                current,
                request.cdiPercentage(),
                normalizeOptionalText(request.notes()),
                now
        ));

        return toResponse(saved);
    }

    @Transactional
    public InvestmentResponse update(Long userId, Long investmentId, UpdateInvestmentRequest request) {
        Investment inv = getOwnedInvestment(userId, investmentId);
        inv.setName(request.name().trim());
        inv.setTicker(normalizeTicker(request.ticker()));
        inv.setAssetClass(request.assetClass());
        inv.setInstitution(normalizeOptionalText(request.institution()));
        // Once an investment has recorded movements, investedAmountCents is controlled
        // exclusively by contributions/redemptions so editing other fields cannot overwrite them.
        if (movementRepository.countByInvestmentId(inv.getId()) == 0L) {
            inv.setInvestedAmountCents(request.investedAmountCents());
        }
        inv.setCurrentValueCents(request.currentValueCents());
        inv.setCdiPercentage(request.cdiPercentage());
        inv.setNotes(normalizeOptionalText(request.notes()));
        inv.setUpdatedAt(OffsetDateTime.now(clock));

        return toResponse(investmentRepository.save(inv));
    }

    @Transactional
    public InvestmentResponse registerMovement(
            Long userId,
            Long investmentId,
            CreateInvestmentMovementRequest request) {
        Investment inv = getOwnedInvestment(userId, investmentId);
        OffsetDateTime now = OffsetDateTime.now(clock);

        if (request.type() == InvestmentMovementType.CONTRIBUTION) {
            inv.setInvestedAmountCents(Math.addExact(inv.getInvestedAmountCents(), request.amountCents()));
            inv.setCurrentValueCents(Math.addExact(inv.getCurrentValueCents(), request.amountCents()));
        } else {
            if (request.amountCents() > inv.getCurrentValueCents()) {
                throw new BusinessException("O valor do resgate não pode ser maior que o saldo atual do investimento.");
            }
            long newCurrent = Math.subtractExact(inv.getCurrentValueCents(), request.amountCents());
            long newInvested = Math.max(0L, inv.getInvestedAmountCents() - request.amountCents());
            inv.setCurrentValueCents(newCurrent);
            inv.setInvestedAmountCents(newInvested);
        }
        inv.setUpdatedAt(now);
        investmentRepository.save(inv);

        movementRepository.save(new InvestmentMovement(
                userId,
                inv.getId(),
                request.type(),
                request.amountCents(),
                request.movementDate(),
                normalizeOptionalText(request.note()),
                now
        ));

        return toResponse(inv);
    }

    @Transactional(readOnly = true)
    public List<InvestmentMovementResponse> listMovements(Long userId, Long investmentId) {
        Investment inv = getOwnedInvestment(userId, investmentId);
        return movementRepository
                .findAllByUserIdAndInvestmentIdOrderByMovementDateDescIdDesc(userId, inv.getId())
                .stream()
                .map(InvestmentMovementResponse::from)
                .toList();
    }

    @Transactional
    public void delete(Long userId, Long investmentId) {
        Investment inv = getOwnedInvestment(userId, investmentId);
        movementRepository.deleteAllByInvestmentId(inv.getId());
        investmentRepository.delete(inv);
    }

    private InvestmentResponse toResponse(Investment inv) {
        long profitLoss = Math.subtractExact(inv.getCurrentValueCents(), inv.getInvestedAmountCents());
        Double profitPercent = PercentageCalculator.calculateProfitPercent(profitLoss, inv.getInvestedAmountCents());
        long movementCount = movementRepository.countByInvestmentId(inv.getId());
        return new InvestmentResponse(
                inv.getId(),
                inv.getName(),
                inv.getTicker(),
                inv.getAssetClass(),
                inv.getAssetClass().getLabelPtBr(),
                inv.getInstitution(),
                inv.getInvestedAmountCents(),
                inv.getCurrentValueCents(),
                profitLoss,
                profitPercent,
                inv.getCdiPercentage(),
                movementCount,
                inv.getNotes(),
                inv.getCreatedAt(),
                inv.getUpdatedAt()
        );
    }

    private Investment getOwnedInvestment(Long userId, Long investmentId) {
        return investmentRepository.findByIdAndUserId(investmentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Investimento não encontrado."));
    }

    private static String normalizeTicker(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    private static String normalizeOptionalText(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }
}
