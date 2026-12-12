package com.financas.card;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "invoice_payment_allocations")
public class InvoicePaymentAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_payment_id", nullable = false)
    private Long invoicePaymentId;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    protected InvoicePaymentAllocation() {
    }

    public InvoicePaymentAllocation(Long invoicePaymentId, Long categoryId, long amountCents) {
        this.invoicePaymentId = invoicePaymentId;
        this.categoryId = categoryId;
        this.amountCents = amountCents;
    }

    public Long getId() {
        return id;
    }

    public Long getInvoicePaymentId() {
        return invoicePaymentId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public long getAmountCents() {
        return amountCents;
    }
}
