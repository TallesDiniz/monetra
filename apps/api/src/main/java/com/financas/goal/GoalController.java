package com.financas.goal;

import com.financas.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/goals")
public class GoalController {

    private final GoalService service;

    public GoalController(GoalService service) {
        this.service = service;
    }

    @GetMapping
    public List<GoalResponse> listGoals(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @RequestParam(defaultValue = "false") boolean includeArchived) {
        return service.list(authUser.userId(), includeArchived);
    }

    @PostMapping
    public ResponseEntity<GoalResponse> createGoal(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @Valid @RequestBody CreateGoalRequest payload) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(authUser.userId(), payload));
    }

    @PutMapping("/{goalId}")
    public GoalResponse updateGoal(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long goalId,
            @Valid @RequestBody UpdateGoalRequest payload) {
        return service.update(authUser.userId(), goalId, payload);
    }

    @PostMapping("/{goalId}/contribute")
    public GoalResponse contribute(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long goalId,
            @Valid @RequestBody ContributeGoalRequest payload) {
        return service.contribute(authUser.userId(), goalId, payload);
    }

    @PostMapping("/{goalId}/archive")
    public GoalResponse archiveGoal(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long goalId) {
        return service.archive(authUser.userId(), goalId);
    }

    @DeleteMapping("/{goalId}")
    public ResponseEntity<Void> deleteGoal(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long goalId) {
        service.delete(authUser.userId(), goalId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{goalId}/items")
    public ResponseEntity<GoalResponse> addItem(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long goalId,
            @Valid @RequestBody CreateGoalItemRequest payload) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.addItem(authUser.userId(), goalId, payload));
    }

    @PutMapping("/{goalId}/items/{itemId}")
    public GoalResponse updateItem(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long goalId,
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateGoalItemRequest payload) {
        return service.updateItem(authUser.userId(), goalId, itemId, payload);
    }

    @DeleteMapping("/{goalId}/items/{itemId}")
    public GoalResponse deleteItem(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @PathVariable Long goalId,
            @PathVariable Long itemId) {
        return service.deleteItem(authUser.userId(), goalId, itemId);
    }
}
