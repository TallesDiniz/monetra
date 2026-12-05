package com.financas.card;

import com.financas.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints de gestao de cartoes de credito do Financas Pessoais (/api/v1/credit-cards).
 */
@RestController
@RequestMapping("/api/v1/credit-cards")
public class CreditCardController {

    private final CreditCardService service;

    public CreditCardController(CreditCardService service) {
        this.service = service;
    }

    @GetMapping
    public List<CreditCardResponse> listUserCards(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @RequestParam(name = "includeArchived", defaultValue = "false") boolean includeArchived) {
        return service.list(authUser.userId(), includeArchived);
    }

    @GetMapping("/{cardId}")
    public CreditCardResponse getUserCard(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long cardId) {
        return service.findById(authUser.userId(), cardId);
    }

    @PostMapping
    public ResponseEntity<CreditCardResponse> registerUserCard(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @Valid @RequestBody CreateCreditCardRequest payload) {
        CreditCardResponse created = service.create(authUser.userId(), payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{cardId}")
    public CreditCardResponse updateUserCard(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long cardId,
            @Valid @RequestBody UpdateCreditCardRequest payload) {
        return service.update(authUser.userId(), cardId, payload);
    }

    @PostMapping("/{cardId}/archive")
    public CreditCardResponse archiveUserCard(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long cardId) {
        return service.archive(authUser.userId(), cardId);
    }

    @DeleteMapping("/{cardId}")
    public ResponseEntity<Void> removeUserCard(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long cardId) {
        service.delete(authUser.userId(), cardId);
        return ResponseEntity.noContent().build();
    }
}
