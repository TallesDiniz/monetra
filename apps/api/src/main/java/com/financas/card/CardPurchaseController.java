package com.financas.card;

import com.financas.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints de compras e parcelamento no cartao de credito (/api/v1/credit-cards/{cardId}/purchases).
 */
@RestController
@RequestMapping("/api/v1/credit-cards/{cardId}/purchases")
public class CardPurchaseController {

    private final CardPurchaseService service;

    public CardPurchaseController(CardPurchaseService service) {
        this.service = service;
    }

    @GetMapping("/{purchaseId}")
    public CardPurchaseResponse getPurchase(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long cardId,
            @PathVariable Long purchaseId) {
        return service.findById(authUser.userId(), cardId, purchaseId);
    }

    @PostMapping
    public ResponseEntity<CardPurchaseResponse> registerPurchase(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long cardId,
            @Valid @RequestBody CreateCardPurchaseRequest payload) {
        CardPurchaseResponse created = service.create(authUser.userId(), cardId, payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{purchaseId}")
    public CardPurchaseResponse updatePurchase(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long cardId,
            @PathVariable Long purchaseId,
            @Valid @RequestBody UpdateCardPurchaseRequest payload) {
        return service.update(authUser.userId(), cardId, purchaseId, payload);
    }

    @DeleteMapping("/{purchaseId}")
    public ResponseEntity<Void> removePurchase(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long cardId,
            @PathVariable Long purchaseId) {
        service.delete(authUser.userId(), cardId, purchaseId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{purchaseId}/installments/{installmentId}")
    public ResponseEntity<Void> removeInstallment(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long cardId,
            @PathVariable Long purchaseId,
            @PathVariable Long installmentId) {
        service.deleteInstallment(authUser.userId(), cardId, purchaseId, installmentId);
        return ResponseEntity.noContent().build();
    }
}
