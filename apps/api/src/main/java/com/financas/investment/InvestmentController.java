package com.financas.investment;

import com.financas.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/investments")
public class InvestmentController {

    private final InvestmentService service;

    public InvestmentController(InvestmentService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public InvestmentPortfolioSummaryResponse getSummary(
            @AuthenticationPrincipal AuthenticatedUser authUser) {
        return service.getSummary(authUser.userId());
    }

    @PostMapping
    public ResponseEntity<InvestmentResponse> create(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @Valid @RequestBody CreateInvestmentRequest payload) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(authUser.userId(), payload));
    }

    @PutMapping("/{investmentId}")
    public InvestmentResponse update(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long investmentId,
            @Valid @RequestBody UpdateInvestmentRequest payload) {
        return service.update(authUser.userId(), investmentId, payload);
    }

    @PostMapping("/{investmentId}/movements")
    public InvestmentResponse registerMovement(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long investmentId,
            @Valid @RequestBody CreateInvestmentMovementRequest payload) {
        return service.registerMovement(authUser.userId(), investmentId, payload);
    }

    @GetMapping("/{investmentId}/movements")
    public List<InvestmentMovementResponse> listMovements(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long investmentId) {
        return service.listMovements(authUser.userId(), investmentId);
    }

    @DeleteMapping("/{investmentId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long investmentId) {
        service.delete(authUser.userId(), investmentId);
        return ResponseEntity.noContent().build();
    }
}
