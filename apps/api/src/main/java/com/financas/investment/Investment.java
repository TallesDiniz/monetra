package com.financas.investment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "investments")
public class Investment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 140)
    private String name;

    @Column(length = 24)
    private String ticker;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_class", nullable = false, length = 24)
    private InvestmentClass assetClass;

    @Column(length = 80)
    private String institution;

    @Column(name = "invested_amount_cents", nullable = false)
    private long investedAmountCents;

    @Column(name = "current_value_cents", nullable = false)
    private long currentValueCents;

    @Column(name = "cdi_percentage")
    private Integer cdiPercentage;

    @Column(length = 500)
    private String notes;

    @Column(name = "archived_at")
    private OffsetDateTime archivedAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected Investment() {
    }

    public Investment(
            Long userId,
            String name,
            String ticker,
            InvestmentClass assetClass,
            String institution,
            long investedAmountCents,
            long currentValueCents,
            Integer cdiPercentage,
            String notes,
            OffsetDateTime now) {
        this.userId = userId;
        this.name = name;
        this.ticker = ticker;
        this.assetClass = assetClass;
        this.institution = institution;
        this.investedAmountCents = investedAmountCents;
        this.currentValueCents = currentValueCents;
        this.cdiPercentage = cdiPercentage;
        this.notes = notes;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTicker() {
        return ticker;
    }

    public void setTicker(String ticker) {
        this.ticker = ticker;
    }

    public InvestmentClass getAssetClass() {
        return assetClass;
    }

    public void setAssetClass(InvestmentClass assetClass) {
        this.assetClass = assetClass;
    }

    public String getInstitution() {
        return institution;
    }

    public void setInstitution(String institution) {
        this.institution = institution;
    }

    public long getInvestedAmountCents() {
        return investedAmountCents;
    }

    public void setInvestedAmountCents(long investedAmountCents) {
        this.investedAmountCents = investedAmountCents;
    }

    public long getCurrentValueCents() {
        return currentValueCents;
    }

    public void setCurrentValueCents(long currentValueCents) {
        this.currentValueCents = currentValueCents;
    }

    public Integer getCdiPercentage() {
        return cdiPercentage;
    }

    public void setCdiPercentage(Integer cdiPercentage) {
        this.cdiPercentage = cdiPercentage;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public OffsetDateTime getArchivedAt() {
        return archivedAt;
    }

    public void setArchivedAt(OffsetDateTime archivedAt) {
        this.archivedAt = archivedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
