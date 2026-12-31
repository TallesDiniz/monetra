package com.financas.account;

import com.financas.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public List<AccountResponse> list(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(name = "includeArchived", defaultValue = "false") boolean includeArchived) {
        return accountService.list(authenticatedUser.userId(), includeArchived);
    }

    @GetMapping("/{accountId}")
    public AccountResponse findById(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long accountId) {
        return accountService.findById(authenticatedUser.userId(), accountId);
    }

    @PostMapping
    public ResponseEntity<AccountResponse> create(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateAccountRequest request) {
        AccountResponse created = accountService.create(authenticatedUser.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{accountId}")
    public AccountResponse rename(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long accountId,
            @Valid @RequestBody UpdateAccountRequest request) {
        return accountService.rename(authenticatedUser.userId(), accountId, request);
    }

    @PostMapping("/{accountId}/archive")
    public AccountResponse archive(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long accountId) {
        return accountService.archive(authenticatedUser.userId(), accountId);
    }

    @PostMapping("/{accountId}/unarchive")
    public AccountResponse unarchive(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long accountId) {
        return accountService.unarchive(authenticatedUser.userId(), accountId);
    }

    @DeleteMapping("/{accountId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long accountId) {
        accountService.delete(authenticatedUser.userId(), accountId);
        return ResponseEntity.noContent().build();
    }
}
