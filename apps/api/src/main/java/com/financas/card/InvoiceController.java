package com.financas.card;

import com.financas.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints de consulta e edição de faturas de cartao e resumo de faturas em aberto.
 */
@RestController
public class InvoiceController {

    private final InvoiceService service;

    public InvoiceController(InvoiceService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/credit-cards/{cardId}/invoices/{yearMonth}")
    public InvoiceDetailResponse getInvoiceByMonth(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long cardId,
            @PathVariable String yearMonth) {
        return service.getInvoice(authUser.userId(), cardId, yearMonth);
    }

    @PutMapping("/api/v1/credit-cards/{cardId}/invoices/{yearMonth}")
    public InvoiceDetailResponse updateInvoiceByMonth(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long cardId,
            @PathVariable String yearMonth,
            @Valid @RequestBody UpdateInvoiceRequest request) {
        return service.updateInvoice(authUser.userId(), cardId, yearMonth, request);
    }

    @GetMapping("/api/v1/invoices/open")
    public List<OpenInvoiceSummaryResponse> listOpenInvoices(
            @AuthenticationPrincipal AuthenticatedUser authUser) {
        return service.listOpenInvoices(authUser.userId());
    }
}
