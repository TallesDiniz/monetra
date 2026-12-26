package com.financas.card;

import com.financas.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invoices/{invoiceId}/payments")
public class InvoicePaymentController {

    private final InvoicePaymentService service;

    public InvoicePaymentController(InvoicePaymentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InvoicePaymentResponse registerPayment(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long invoiceId,
            @Valid @RequestBody CreateInvoicePaymentRequest request) {
        return service.registerPayment(authUser.userId(), invoiceId, request);
    }

    @GetMapping
    public List<InvoicePaymentResponse> listPayments(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long invoiceId) {
        return service.listPayments(authUser.userId(), invoiceId);
    }

    @PutMapping("/{paymentId}")
    public InvoicePaymentResponse updatePayment(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long invoiceId,
            @PathVariable Long paymentId,
            @Valid @RequestBody UpdateInvoicePaymentRequest request) {
        return service.updatePayment(authUser.userId(), invoiceId, paymentId, request);
    }

    @DeleteMapping("/{paymentId}")
    public ResponseEntity<Void> deletePayment(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long invoiceId,
            @PathVariable Long paymentId) {
        service.deletePayment(authUser.userId(), invoiceId, paymentId);
        return ResponseEntity.noContent().build();
    }
}
