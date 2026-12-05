package com.financas.category;

import com.financas.exception.BusinessException;
import com.financas.exception.ConflictException;
import com.financas.exception.ResourceNotFoundException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final List<CategoryUsagePort> usagePorts;
    private final Clock clock;

    public CategoryService(
            CategoryRepository categoryRepository,
            List<CategoryUsagePort> usagePorts,
            Clock clock) {
        this.categoryRepository = categoryRepository;
        this.usagePorts = usagePorts;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list(Long userId, CategoryType type, boolean includeArchived) {
        List<Category> categories;
        if (type != null) {
            categories = includeArchived
                    ? categoryRepository.findAllByUserIdAndTypeOrderByNameAsc(userId, type)
                    : categoryRepository.findAllByUserIdAndTypeAndArchivedAtIsNullOrderByNameAsc(userId, type);
        } else {
            categories = includeArchived
                    ? categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId)
                    : categoryRepository.findAllByUserIdAndArchivedAtIsNullOrderByTypeAscNameAsc(userId);
        }

        return categories.stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional
    public CategoryResponse create(Long userId, CreateCategoryRequest request) {
        String normalizedName = normalizeName(request.name());
        if (categoryRepository.existsByUserIdAndTypeAndNormalizedName(userId, request.type(), normalizedName)) {
            throw new ConflictException("Já existe uma categoria com este nome para este tipo.");
        }

        Category category = new Category(
                userId,
                request.name(),
                request.type(),
                OffsetDateTime.now(clock)
        );
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse rename(Long userId, Long categoryId, UpdateCategoryRequest request) {
        Category category = getOwnedCategory(userId, categoryId);
        String normalizedName = normalizeName(request.name());

        if (categoryRepository.existsByUserIdAndTypeAndNormalizedNameAndIdNot(
                userId, category.getType(), normalizedName, category.getId())) {
            throw new ConflictException("Já existe uma categoria com este nome para este tipo.");
        }

        category.setName(request.name());
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse archive(Long userId, Long categoryId) {
        Category category = getOwnedCategory(userId, categoryId);
        if (category.getArchivedAt() != null) {
            throw new BusinessException("Esta categoria já está arquivada.");
        }
        category.setArchivedAt(OffsetDateTime.now(clock));
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void delete(Long userId, Long categoryId) {
        Category category = getOwnedCategory(userId, categoryId);
        boolean hasHistory = usagePorts.stream()
                .anyMatch(port -> port.hasHistory(userId, category.getId()));
        if (hasHistory) {
            throw new BusinessException(
                    "Esta categoria possui histórico de movimentações e não pode ser excluída. Arquive-a para preservar os relatórios."
            );
        }
        categoryRepository.delete(category);
    }

    private Category getOwnedCategory(Long userId, Long categoryId) {
        return categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada."));
    }

    private String normalizeName(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }
}
