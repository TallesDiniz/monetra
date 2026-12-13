package com.financas.card;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "installments")
public class Installment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "card_purchase_id", nullable = false)
    private Long cardPurchaseId;

    @Column(name = "invoice_id", nullable = false)
    private Long invoiceId;

    @Column(name = "installment_number", nullable = false)
    private int installmentNumber;

    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    protected Installment() {
    }

    public Installment(
            Long cardPurchaseId,
            Long invoiceId,
            int installmentNumber,
            long amountCents) {
        this.cardPurchaseId = cardPurchaseId;
        this.invoiceId = invoiceId;
        this.installmentNumber = installmentNumber;
        this.amountCents = amountCents;
    }

    public Long getId() {
        return id;
    }

    public Long getCardPurchaseId() {
        return cardPurchaseId;
    }

    public Long getInvoiceId() {
        return invoiceId;
    }

    public int getInstallmentNumber() {
        return installmentNumber;
    }

    public void setInstallmentNumber(int installmentNumber) {
        this.installmentNumber = installmentNumber;
    }

    public long getAmountCents() {
        return amountCents;
    }
}
