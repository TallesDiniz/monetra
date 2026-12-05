package com.financas.category;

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
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<CategoryResponse> list(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(name = "type", required = false) CategoryType type,
            @RequestParam(name = "includeArchived", defaultValue = "false") boolean includeArchived) {
        return categoryService.list(authenticatedUser.userId(), type, includeArchived);
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> create(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateCategoryRequest request) {
        CategoryResponse created = categoryService.create(authenticatedUser.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{categoryId}")
    public CategoryResponse rename(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long categoryId,
            @Valid @RequestBody UpdateCategoryRequest request) {
        return categoryService.rename(authenticatedUser.userId(), categoryId, request);
    }

    @PostMapping("/{categoryId}/archive")
    public CategoryResponse archive(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long categoryId) {
        return categoryService.archive(authenticatedUser.userId(), categoryId);
    }

    @DeleteMapping("/{categoryId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long categoryId) {
        categoryService.delete(authenticatedUser.userId(), categoryId);
        return ResponseEntity.noContent().build();
    }
}
