package com.stockflowai.modules.product.service;

import com.stockflowai.common.exception.BadRequestException;
import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.modules.inventory.repository.InventoryRepository;
import com.stockflowai.modules.product.dto.ProductRequest;
import com.stockflowai.modules.product.dto.ProductResponse;
import com.stockflowai.modules.product.entity.Category;
import com.stockflowai.modules.product.entity.Product;
import com.stockflowai.modules.product.repository.CategoryRepository;
import com.stockflowai.modules.product.repository.ProductRepository;
import com.stockflowai.modules.supplier.entity.Supplier;
import com.stockflowai.modules.supplier.repository.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService Unit Tests")
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private InventoryRepository inventoryRepository;

    @InjectMocks
    private ProductService productService;

    private Product testProduct;
    private Category testCategory;
    private Supplier testSupplier;

    @BeforeEach
    void setUp() {
        testCategory = new Category();
        testCategory.setId(1L);
        testCategory.setName("Electronics");

        testSupplier = new Supplier();
        testSupplier.setId(1L);
        testSupplier.setCompanyName("TechSupply Inc.");

        testProduct = Product.builder()
                .id("prod-uuid-1")
                .name("iPhone 15 Pro")
                .sku("ELEC-IPH15PRO")
                .barcode("8901234567890")
                .purchasePrice(899.00)
                .sellingPrice(1199.00)
                .gstPercentage(18.0)
                .category(testCategory)
                .supplier(testSupplier)
                .build();
    }

    @Nested
    @DisplayName("getAllProducts()")
    class GetAllProducts {

        @Test
        @DisplayName("should return paginated products without query")
        void shouldReturnAllProductsPaginated() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Product> page = new PageImpl<>(List.of(testProduct), pageable, 1);
            given(productRepository.findAll(pageable)).willReturn(page);
            given(inventoryRepository.getTotalStockByProduct("prod-uuid-1")).willReturn(150);

            Page<ProductResponse> result = productService.getAllProducts(null, pageable);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getName()).isEqualTo("iPhone 15 Pro");
            assertThat(result.getContent().get(0).getTotalStock()).isEqualTo(150);
        }

        @Test
        @DisplayName("should search products by query")
        void shouldSearchProductsByQuery() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Product> page = new PageImpl<>(List.of(testProduct), pageable, 1);
            given(productRepository.searchProducts("iPhone", pageable)).willReturn(page);
            given(inventoryRepository.getTotalStockByProduct("prod-uuid-1")).willReturn(150);

            Page<ProductResponse> result = productService.getAllProducts("iPhone", pageable);

            assertThat(result.getContent()).hasSize(1);
            then(productRepository).should().searchProducts("iPhone", pageable);
            then(productRepository).should(never()).findAll(pageable);
        }
    }

    @Nested
    @DisplayName("getProductById()")
    class GetProductById {

        @Test
        @DisplayName("should return product when found")
        void shouldReturnProductWhenFound() {
            given(productRepository.findById("prod-uuid-1")).willReturn(Optional.of(testProduct));
            given(inventoryRepository.getTotalStockByProduct("prod-uuid-1")).willReturn(50);

            ProductResponse response = productService.getProductById("prod-uuid-1");

            assertThat(response.getId()).isEqualTo("prod-uuid-1");
            assertThat(response.getSku()).isEqualTo("ELEC-IPH15PRO");
            assertThat(response.getCategoryName()).isEqualTo("Electronics");
            assertThat(response.getSupplierName()).isEqualTo("TechSupply Inc.");
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when product not found")
        void shouldThrowWhenProductNotFound() {
            given(productRepository.findById("nonexistent")).willReturn(Optional.empty());

            assertThatThrownBy(() -> productService.getProductById("nonexistent"))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("getProductByBarcode()")
    class GetProductByBarcode {

        @Test
        @DisplayName("should find product by barcode")
        void shouldFindByBarcode() {
            given(productRepository.findByBarcode("8901234567890")).willReturn(Optional.of(testProduct));
            given(inventoryRepository.getTotalStockByProduct("prod-uuid-1")).willReturn(75);

            ProductResponse response = productService.getProductByBarcode("8901234567890");

            assertThat(response.getBarcode()).isEqualTo("8901234567890");
            assertThat(response.getTotalStock()).isEqualTo(75);
        }
    }

    @Nested
    @DisplayName("createProduct()")
    class CreateProduct {

        @Test
        @DisplayName("should create a new product with barcode and QR code generation")
        void shouldCreateNewProduct() {
            ProductRequest request = new ProductRequest();
            request.setName("MacBook Air M3");
            request.setSku("ELEC-MBA-M3");
            request.setBarcode("8901234567899");
            request.setPurchasePrice(999.00);
            request.setSellingPrice(1299.00);
            request.setGstPercentage(18.0);
            request.setCategoryId(1L);
            request.setSupplierId(1L);

            given(productRepository.findBySku("ELEC-MBA-M3")).willReturn(Optional.empty());
            given(categoryRepository.findById(1L)).willReturn(Optional.of(testCategory));
            given(supplierRepository.findById(1L)).willReturn(Optional.of(testSupplier));
            given(productRepository.save(any(Product.class))).willAnswer(invocation -> {
                Product p = invocation.getArgument(0);
                p.setId("new-prod-uuid");
                return p;
            });
            given(inventoryRepository.getTotalStockByProduct("new-prod-uuid")).willReturn(0);

            ProductResponse response = productService.createProduct(request);

            assertThat(response.getName()).isEqualTo("MacBook Air M3");
            assertThat(response.getSku()).isEqualTo("ELEC-MBA-M3");
            assertThat(response.getSellingPrice()).isEqualTo(1299.00);
            then(productRepository).should().save(any(Product.class));
        }

        @Test
        @DisplayName("should throw if SKU already exists")
        void shouldThrowOnDuplicateSku() {
            ProductRequest request = new ProductRequest();
            request.setName("Duplicate Product");
            request.setSku("ELEC-IPH15PRO");

            given(productRepository.findBySku("ELEC-IPH15PRO")).willReturn(Optional.of(testProduct));

            assertThatThrownBy(() -> productService.createProduct(request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("SKU already exists");
        }

        @Test
        @DisplayName("should fallback barcode to SKU when barcode is empty")
        void shouldFallbackBarcodeToSku() {
            ProductRequest request = new ProductRequest();
            request.setName("No Barcode Product");
            request.setSku("MISC-NB001");
            request.setBarcode(""); // empty barcode
            request.setPurchasePrice(10.00);
            request.setSellingPrice(15.00);

            given(productRepository.findBySku("MISC-NB001")).willReturn(Optional.empty());
            given(productRepository.save(any(Product.class))).willAnswer(invocation -> {
                Product p = invocation.getArgument(0);
                p.setId("fallback-uuid");
                return p;
            });
            given(inventoryRepository.getTotalStockByProduct("fallback-uuid")).willReturn(0);

            ProductResponse response = productService.createProduct(request);

            assertThat(response.getBarcode()).isEqualTo("MISC-NB001");
        }
    }

    @Nested
    @DisplayName("deleteProduct()")
    class DeleteProduct {

        @Test
        @DisplayName("should delete existing product")
        void shouldDeleteProduct() {
            given(productRepository.existsById("prod-uuid-1")).willReturn(true);

            productService.deleteProduct("prod-uuid-1");

            then(productRepository).should().deleteById("prod-uuid-1");
        }

        @Test
        @DisplayName("should throw if product doesn't exist")
        void shouldThrowOnDeleteNonexistent() {
            given(productRepository.existsById("nonexistent")).willReturn(false);

            assertThatThrownBy(() -> productService.deleteProduct("nonexistent"))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
