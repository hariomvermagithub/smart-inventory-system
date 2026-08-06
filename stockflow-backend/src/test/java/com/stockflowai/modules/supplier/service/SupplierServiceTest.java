package com.stockflowai.modules.supplier.service;

import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.modules.supplier.dto.SupplierRequest;
import com.stockflowai.modules.supplier.dto.SupplierResponse;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
@DisplayName("SupplierService Unit Tests")
class SupplierServiceTest {

    @Mock
    private SupplierRepository supplierRepository;

    @Mock
    private com.stockflowai.modules.product.repository.ProductRepository productRepository;

    @InjectMocks
    private SupplierService supplierService;

    private Supplier supplier1;
    private Supplier supplier2;

    @BeforeEach
    void setUp() {
        supplier1 = Supplier.builder()
                .id(1L)
                .companyName("Supplier A")
                .contactPerson("John Doe")
                .email("supplier.a@example.com")
                .phone("1234567890")
                .address("123 Main St")
                .rating(4.5)
                .createdAt(LocalDateTime.now())
                .build();

        supplier2 = Supplier.builder()
                .id(2L)
                .companyName("Supplier B")
                .contactPerson("Jane Smith")
                .email("supplier.b@example.com")
                .phone("0987654321")
                .address("456 Elm St")
                .rating(3.8)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Nested
    @DisplayName("getAllSuppliers()")
    class GetAllSuppliers {
        @Test
        @DisplayName("should return a list of SupplierResponses")
        void shouldReturnSupplierList() {
            given(supplierRepository.findAll()).willReturn(List.of(supplier1, supplier2));

            List<SupplierResponse> result = supplierService.getAllSuppliers();

            assertThat(result).hasSize(2);
            assertThat(result.get(0).getCompanyName()).isEqualTo("Supplier A");
            assertThat(result.get(1).getCompanyName()).isEqualTo("Supplier B");
            then(supplierRepository).should().findAll();
        }
    }

    @Nested
    @DisplayName("getSupplierById()")
    class GetSupplierById {
        @Test
        @DisplayName("should return SupplierResponse when supplier exists")
        void shouldReturnSupplierWhenFound() {
            given(supplierRepository.findById(1L)).willReturn(Optional.of(supplier1));

            SupplierResponse result = supplierService.getSupplierById(1L);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getCompanyName()).isEqualTo("Supplier A");
            then(supplierRepository).should().findById(1L);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when supplier does not exist")
        void shouldThrowWhenNotFound() {
            given(supplierRepository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> supplierService.getSupplierById(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("createSupplier()")
    class CreateSupplier {
        @Test
        @DisplayName("should create and save supplier successfully")
        void shouldCreateSupplier() {
            SupplierRequest request = SupplierRequest.builder()
                    .companyName("New Supplier")
                    .contactPerson("Alice Johnson")
                    .email("alice@example.com")
                    .phone("1112223333")
                    .address("789 Oak Rd")
                    .rating(4.8)
                    .build();

            given(supplierRepository.save(any(Supplier.class))).willAnswer(inv -> {
                Supplier saved = inv.getArgument(0);
                saved.setId(100L);
                saved.setCreatedAt(LocalDateTime.now());
                return saved;
            });

            SupplierResponse result = supplierService.createSupplier(request);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(100L);
            assertThat(result.getCompanyName()).isEqualTo("New Supplier");
            assertThat(result.getRating()).isEqualTo(4.8);
            then(supplierRepository).should().save(any(Supplier.class));
        }

        @Test
        @DisplayName("should fallback rating to 5.0 when rating is null")
        void shouldFallbackRatingToDefault() {
            SupplierRequest request = SupplierRequest.builder()
                    .companyName("No Rating Supplier")
                    .build();

            given(supplierRepository.save(any(Supplier.class))).willAnswer(inv -> {
                Supplier saved = inv.getArgument(0);
                saved.setId(101L);
                return saved;
            });

            SupplierResponse result = supplierService.createSupplier(request);

            assertThat(result.getRating()).isEqualTo(5.0);
        }
    }

    @Nested
    @DisplayName("updateSupplier()")
    class UpdateSupplier {
        @Test
        @DisplayName("should update existing supplier fields")
        void shouldUpdateSupplier() {
            SupplierRequest request = SupplierRequest.builder()
                    .companyName("Updated Supplier A")
                    .contactPerson("John Doe II")
                    .email("supplier.a.new@example.com")
                    .phone("1234567890")
                    .address("123 Main St Suite B")
                    .rating(4.7)
                    .build();

            given(supplierRepository.findById(1L)).willReturn(Optional.of(supplier1));
            given(supplierRepository.save(any(Supplier.class))).willAnswer(inv -> inv.getArgument(0));

            SupplierResponse result = supplierService.updateSupplier(1L, request);

            assertThat(result.getCompanyName()).isEqualTo("Updated Supplier A");
            assertThat(result.getContactPerson()).isEqualTo("John Doe II");
            assertThat(result.getEmail()).isEqualTo("supplier.a.new@example.com");
            assertThat(result.getRating()).isEqualTo(4.7);
            then(supplierRepository).should().save(supplier1);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when updating non-existent supplier")
        void shouldThrowOnUpdateNotFound() {
            SupplierRequest request = SupplierRequest.builder().companyName("Invalid").build();
            given(supplierRepository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> supplierService.updateSupplier(99L, request))
                    .isInstanceOf(ResourceNotFoundException.class);
            then(supplierRepository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("deleteSupplier()")
    class DeleteSupplier {
        @Test
        @DisplayName("should delete supplier when exists and no linked products")
        void shouldDeleteSupplier() {
            given(supplierRepository.existsById(1L)).willReturn(true);
            given(productRepository.countBySupplierId(1L)).willReturn(0L);

            supplierService.deleteSupplier(1L);

            then(supplierRepository).should().deleteById(1L);
        }

        @Test
        @DisplayName("should throw BadRequestException when products are linked to supplier")
        void shouldThrowWhenProductsLinked() {
            given(supplierRepository.existsById(1L)).willReturn(true);
            given(productRepository.countBySupplierId(1L)).willReturn(3L);

            assertThatThrownBy(() -> supplierService.deleteSupplier(1L))
                    .isInstanceOf(com.stockflowai.common.exception.BadRequestException.class)
                    .hasMessageContaining("3 product(s) are still linked");

            then(supplierRepository).should(never()).deleteById(any());
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when deleting non-existent supplier")
        void shouldThrowOnDeleteNotFound() {
            given(supplierRepository.existsById(99L)).willReturn(false);

            assertThatThrownBy(() -> supplierService.deleteSupplier(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
            then(supplierRepository).should(never()).deleteById(any());
        }
    }
}
