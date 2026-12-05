package com.financas.category;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.financas.config.TimeZoneConfig;
import com.financas.exception.BusinessException;
import com.financas.exception.ConflictException;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryUsagePort usagePort;

    private CategoryService categoryService;
    private Clock fixedClock;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(Instant.parse("2027-03-10T15:00:00Z"), TimeZoneConfig.APP_ZONE_ID);
        categoryService = new CategoryService(categoryRepository, List.of(usagePort), fixedClock);
    }

    @Test
    void blocksPhysicalDeletionWhenCategoryHasHistory() throws Exception {
        Category category = createCategoryWithId(20L, 1L, "Alimentação", CategoryType.EXPENSE);
        when(categoryRepository.findByIdAndUserId(20L, 1L)).thenReturn(Optional.of(category));
        when(usagePort.hasHistory(1L, 20L)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.delete(1L, 20L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Esta categoria possui histórico de movimentações e não pode ser excluída. Arquive-a para preservar os relatórios.");

        verify(categoryRepository, never()).delete(category);
    }

    @Test
    void allowsPhysicalDeletionWhenCategoryHasNoHistory() throws Exception {
        Category category = createCategoryWithId(20L, 1L, "Temporária", CategoryType.EXPENSE);
        when(categoryRepository.findByIdAndUserId(20L, 1L)).thenReturn(Optional.of(category));
        when(usagePort.hasHistory(1L, 20L)).thenReturn(false);

        categoryService.delete(1L, 20L);

        verify(categoryRepository).delete(category);
    }

    @Test
    void rejectsDuplicateCategoryNameCaseInsensitively() {
        when(categoryRepository.existsByUserIdAndTypeAndNormalizedName(1L, CategoryType.EXPENSE, "mercado"))
                .thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(1L, new CreateCategoryRequest("  MERCADO ", CategoryType.EXPENSE)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Já existe uma categoria com este nome para este tipo.");
    }

    @Test
    void rejectsArchivingAlreadyArchivedCategory() throws Exception {
        Category category = createCategoryWithId(20L, 1L, "Antiga", CategoryType.INCOME);
        category.setArchivedAt(OffsetDateTime.now(fixedClock));
        when(categoryRepository.findByIdAndUserId(20L, 1L)).thenReturn(Optional.of(category));

        assertThatThrownBy(() -> categoryService.archive(1L, 20L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Esta categoria já está arquivada.");
    }

    private Category createCategoryWithId(Long id, Long userId, String name, CategoryType type) throws Exception {
        Category category = new Category(userId, name, type, OffsetDateTime.now(fixedClock));
        Field idField = Category.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(category, id);
        return category;
    }
}
