package com.financas.investment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "investment_movements")
public class InvestmentMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "investment_id", nullable = false)
    private Long investmentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvestmentMovementType type;

    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    @Column(name = "movement_date", nullable = false)
    private LocalDate movementDate;

    @Column(length = 255)
    private String note;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected InvestmentMovement() {
    }

    public InvestmentMovement(
            Long userId,
            Long investmentId,
            InvestmentMovementType type,
            long amountCents,
            LocalDate movementDate,
            String note,
            OffsetDateTime createdAt) {
        this.userId = userId;
        this.investmentId = investmentId;
        this.type = type;
        this.amountCents = amountCents;
        this.movementDate = movementDate;
        this.note = note;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getInvestmentId() {
        return investmentId;
    }

    public InvestmentMovementType getType() {
        return type;
    }

    public long getAmountCents() {
        return amountCents;
    }

    public LocalDate getMovementDate() {
        return movementDate;
    }

    public String getNote() {
        return note;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
