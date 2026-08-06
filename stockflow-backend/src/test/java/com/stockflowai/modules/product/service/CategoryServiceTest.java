package com.stockflowai.modules.product.service;

import com.stockflowai.common.exception.BadRequestException;
import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.modules.product.dto.CategoryRequest;
import com.stockflowai.modules.product.dto.CategoryResponse;
import com.stockflowai.modules.product.entity.Category;
import com.stockflowai.modules.product.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService Unit Tests")
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    private Category testCategory;
    private Category parentCategory;

    @BeforeEach
    void setUp() {
        parentCategory = Category.builder()
                .id(1L)
                .name("Electronics")
                .description("All electronic items")
                .icon("laptop")
                .build();

        testCategory = Category.builder()
                .id(2L)
                .name("Smartphones")
                .description("Mobile phones")
                .icon("phone")
                .parentCategory(parentCategory)
                .build();
    }

    @Nested
    @DisplayName("getAllCategories()")
    class GetAllCategories {
        @Test
        @DisplayName("should return a list of category responses")
        void shouldReturnCategories() {
            given(categoryRepository.findAll()).willReturn(List.of(testCategory));

            List<CategoryResponse> result = categoryService.getAllCategories();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getName()).isEqualTo("Smartphones");
            assertThat(result.get(0).getParentCategoryName()).isEqualTo("Electronics");
            then(categoryRepository).should().findAll();
        }
    }

    @Nested
    @DisplayName("getCategoryById()")
    class GetCategoryById {
        @Test
        @DisplayName("should return category response when category exists")
        void shouldReturnCategoryWhenExists() {
            given(categoryRepository.findById(2L)).willReturn(Optional.of(testCategory));

            CategoryResponse result = categoryService.getCategoryById(2L);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(2L);
            assertThat(result.getName()).isEqualTo("Smartphones");
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when category does not exist")
        void shouldThrowWhenNotFound() {
            given(categoryRepository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> categoryService.getCategoryById(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("createCategory()")
    class CreateCategory {
        @Test
        @DisplayName("should create category successfully when name is unique and no parent exists")
        void shouldCreateCategoryWithoutParent() {
            CategoryRequest request = new CategoryRequest();
            request.setName("Appliances");
            request.setDescription("Home appliances");
            request.setIcon("tv");

            given(categoryRepository.findByName("Appliances")).willReturn(Optional.empty());
            given(categoryRepository.save(any(Category.class))).willAnswer(inv -> {
                Category saved = inv.getArgument(0);
                saved.setId(10L);
                return saved;
            });

            CategoryResponse result = categoryService.createCategory(request);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(10L);
            assertThat(result.getName()).isEqualTo("Appliances");
            assertThat(result.getParentCategoryId()).isNull();
            then(categoryRepository).should().save(any(Category.class));
        }

        @Test
        @DisplayName("should create category with parent successfully")
        void shouldCreateCategoryWithParent() {
            CategoryRequest request = new CategoryRequest();
            request.setName("Accessories");
            request.setParentId(1L);

            given(categoryRepository.findByName("Accessories")).willReturn(Optional.empty());
            given(categoryRepository.findById(1L)).willReturn(Optional.of(parentCategory));
            given(categoryRepository.save(any(Category.class))).willAnswer(inv -> {
                Category saved = inv.getArgument(0);
                saved.setId(11L);
                return saved;
            });

            CategoryResponse result = categoryService.createCategory(request);

            assertThat(result.getParentCategoryId()).isEqualTo(1L);
            assertThat(result.getParentCategoryName()).isEqualTo("Electronics");
        }

        @Test
        @DisplayName("should throw BadRequestException when category name already exists")
        void shouldThrowOnDuplicateName() {
            CategoryRequest request = new CategoryRequest();
            request.setName("Electronics");

            given(categoryRepository.findByName("Electronics")).willReturn(Optional.of(parentCategory));

            assertThatThrownBy(() -> categoryService.createCategory(request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("already exists");
        }
    }

    @Nested
    @DisplayName("updateCategory()")
    class UpdateCategory {
        @Test
        @DisplayName("should update category fields successfully")
        void shouldUpdateCategory() {
            CategoryRequest request = new CategoryRequest();
            request.setName("Premium Smartphones");
            request.setDescription("High end phones");
            request.setIcon("phone-gold");
            request.setParentId(1L);

            given(categoryRepository.findById(2L)).willReturn(Optional.of(testCategory));
            given(categoryRepository.findByName("Premium Smartphones")).willReturn(Optional.empty());
            given(categoryRepository.findById(1L)).willReturn(Optional.of(parentCategory));
            given(categoryRepository.save(any(Category.class))).willAnswer(inv -> inv.getArgument(0));

            CategoryResponse result = categoryService.updateCategory(2L, request);

            assertThat(result.getName()).isEqualTo("Premium Smartphones");
            assertThat(result.getDescription()).isEqualTo("High end phones");
            assertThat(result.getIcon()).isEqualTo("phone-gold");
            assertThat(result.getParentCategoryId()).isEqualTo(1L);
        }

        @Test
        @DisplayName("should throw BadRequestException when attempting to set parent to itself")
        void shouldThrowWhenParentIsItself() {
            CategoryRequest request = new CategoryRequest();
            request.setName("Smartphones");
            request.setParentId(2L); // itself

            given(categoryRepository.findById(2L)).willReturn(Optional.of(testCategory));

            assertThatThrownBy(() -> categoryService.updateCategory(2L, request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("cannot be its own parent");
        }
    }

    @Nested
    @DisplayName("deleteCategory()")
    class DeleteCategory {
        @Test
        @DisplayName("should delete category when it exists")
        void shouldDeleteCategory() {
            given(categoryRepository.existsById(2L)).willReturn(true);

            categoryService.deleteCategory(2L);

            then(categoryRepository).should().deleteById(2L);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when category does not exist")
        void shouldThrowOnDeleteNotFound() {
            given(categoryRepository.existsById(99L)).willReturn(false);

            assertThatThrownBy(() -> categoryService.deleteCategory(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
