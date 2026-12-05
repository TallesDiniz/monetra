package com.financas.transaction;

import com.financas.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints de receitas e despesas em conta do Financas Pessoais (/api/v1/transactions).
 */
@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @GetMapping
    public List<TransactionResponse> listFinancasTransactions(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @RequestParam(name = "year", required = false) Integer year,
            @RequestParam(name = "month", required = false) Integer month,
            @RequestParam(name = "type", required = false) TransactionType type,
            @RequestParam(name = "accountId", required = false) Long accountId,
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        return service.list(authUser.userId(), year, month, type, accountId, categoryId);
    }

    @GetMapping("/{transactionId}")
    public TransactionResponse getFinancasTransaction(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long transactionId) {
        return service.findById(authUser.userId(), transactionId);
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> registerFinancasTransaction(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @Valid @RequestBody CreateTransactionRequest payload) {
        TransactionResponse out = service.create(authUser.userId(), payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(out);
    }

    @PutMapping("/{transactionId}")
    public TransactionResponse updateFinancasTransaction(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long transactionId,
            @Valid @RequestBody UpdateTransactionRequest payload) {
        return service.update(authUser.userId(), transactionId, payload);
    }

    @DeleteMapping("/{transactionId}")
    public ResponseEntity<Void> removeFinancasTransaction(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long transactionId) {
        service.delete(authUser.userId(), transactionId);
        return ResponseEntity.noContent().build();
    }
}
