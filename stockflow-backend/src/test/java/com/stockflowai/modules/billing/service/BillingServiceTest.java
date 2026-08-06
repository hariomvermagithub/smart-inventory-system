package com.stockflowai.modules.billing.service;

import com.stockflowai.common.exception.BadRequestException;
import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.modules.billing.dto.BillItemRequest;
import com.stockflowai.modules.billing.dto.BillRequest;
import com.stockflowai.modules.billing.dto.BillResponse;
import com.stockflowai.modules.billing.entity.InvoiceItem;
import com.stockflowai.modules.billing.entity.Payment;
import com.stockflowai.modules.billing.entity.Sale;
import com.stockflowai.modules.billing.repository.InvoiceItemRepository;
import com.stockflowai.modules.billing.repository.InvoiceRepository;
import com.stockflowai.modules.billing.repository.PaymentRepository;
import com.stockflowai.modules.billing.repository.SaleRepository;
import com.stockflowai.modules.inventory.entity.Inventory;
import com.stockflowai.modules.inventory.entity.StockHistory;
import com.stockflowai.modules.inventory.repository.InventoryRepository;
import com.stockflowai.modules.inventory.repository.StockHistoryRepository;
import com.stockflowai.modules.product.entity.Product;
import com.stockflowai.modules.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BillingService Unit Tests")
class BillingServiceTest {

    @Mock private SaleRepository saleRepository;
    @Mock private InvoiceRepository invoiceRepository;
    @Mock private InvoiceItemRepository invoiceItemRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private ProductRepository productRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private StockHistoryRepository stockHistoryRepository;
    @Mock private PdfGenerationService pdfGenerationService;
    @Mock private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private BillingService billingService;

    private Product productA;
    private Inventory inventoryA;

    @BeforeEach
    void setUp() {
        productA = Product.builder()
                .id("prod-a")
                .name("Wireless Mouse")
                .sku("ELEC-WM001")
                .sellingPrice(29.99)
                .gstPercentage(18.0)
                .build();

        inventoryA = Inventory.builder()
                .id(1L)
                .product(productA)
                .quantity(100)
                .minStockLevel(10)
                .build();

        // Mock the security context for cashier identification
        SecurityContext securityContext = mock(SecurityContext.class);
        Authentication authentication = mock(Authentication.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        lenient().when(authentication.getName()).thenReturn("cashier1");
        SecurityContextHolder.setContext(securityContext);
    }

    @Nested
    @DisplayName("checkout()")
    class Checkout {

        @Test
        @DisplayName("should process a single-item checkout successfully")
        void shouldProcessSingleItemCheckout() throws IOException {
            // Given
            BillItemRequest item = new BillItemRequest();
            item.setProductId("prod-a");
            item.setWarehouseId(1L);
            item.setQuantity(2);

            BillRequest request = new BillRequest();
            request.setItems(List.of(item));
            request.setDiscount(5.0);
            request.setPaymentMethod(Sale.PaymentMethod.CASH);

            given(productRepository.findById("prod-a")).willReturn(Optional.of(productA));
            given(inventoryRepository.findByProductIdAndWarehouseId("prod-a", 1L))
                    .willReturn(Optional.of(inventoryA));
            given(saleRepository.save(any(Sale.class))).willAnswer(invocation -> {
                Sale s = invocation.getArgument(0);
                s.setId("1");
                s.setCreatedAt(LocalDateTime.now());
                return s;
            });
            given(invoiceItemRepository.saveAll(anyList())).willAnswer(i -> i.getArgument(0));
            given(pdfGenerationService.generateInvoicePdf(any(), anyList()))
                    .willReturn("/invoices/INV-test.pdf");

            // When
            BillResponse response = billingService.checkout(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getInvoiceNumber()).startsWith("INV-");
            assertThat(response.getItems()).hasSize(1);
            assertThat(response.getPdfUrl()).isEqualTo("/invoices/INV-test.pdf");

            // Verify stock was deducted: 100 - 2 = 98
            assertThat(inventoryA.getQuantity()).isEqualTo(98);

            // Verify all persistence calls
            then(inventoryRepository).should().saveAll(anyList());
            then(stockHistoryRepository).should().saveAll(anyList());
            then(saleRepository).should().save(any(Sale.class));
            then(paymentRepository).should().save(any(Payment.class));
            then(invoiceRepository).should().save(any());
        }

        @Test
        @DisplayName("should calculate correct GST amounts")
        void shouldCalculateCorrectGst() throws IOException {
            BillItemRequest item = new BillItemRequest();
            item.setProductId("prod-a");
            item.setWarehouseId(1L);
            item.setQuantity(3); // 3 x $29.99 = $89.97 subtotal, 18% GST = $16.1946

            BillRequest request = new BillRequest();
            request.setItems(List.of(item));
            request.setDiscount(0.0);
            request.setPaymentMethod(Sale.PaymentMethod.CARD);
            request.setTransactionId("TXN-12345");

            given(productRepository.findById("prod-a")).willReturn(Optional.of(productA));
            given(inventoryRepository.findByProductIdAndWarehouseId("prod-a", 1L))
                    .willReturn(Optional.of(inventoryA));
            given(saleRepository.save(any(Sale.class))).willAnswer(invocation -> {
                Sale s = invocation.getArgument(0);
                s.setId("2");
                s.setCreatedAt(LocalDateTime.now());
                return s;
            });
            given(invoiceItemRepository.saveAll(anyList())).willAnswer(i -> i.getArgument(0));

            BillResponse response = billingService.checkout(request);

            // GST: 89.97 * 0.18 = 16.1946
            assertThat(response.getGstAmount()).isCloseTo(16.1946, within(0.01));
            // Total: 89.97 + 16.1946 = 106.1646
            assertThat(response.getTotalAmount()).isCloseTo(106.1646, within(0.01));
        }

        @Test
        @DisplayName("should throw BadRequestException when insufficient stock")
        void shouldThrowOnInsufficientStock() {
            inventoryA.setQuantity(1); // only 1 in stock

            BillItemRequest item = new BillItemRequest();
            item.setProductId("prod-a");
            item.setWarehouseId(1L);
            item.setQuantity(5); // requesting 5

            BillRequest request = new BillRequest();
            request.setItems(List.of(item));
            request.setPaymentMethod(Sale.PaymentMethod.CASH);

            given(productRepository.findById("prod-a")).willReturn(Optional.of(productA));
            given(inventoryRepository.findByProductIdAndWarehouseId("prod-a", 1L))
                    .willReturn(Optional.of(inventoryA));

            assertThatThrownBy(() -> billingService.checkout(request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Insufficient stock");
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when product not found")
        void shouldThrowOnProductNotFound() {
            BillItemRequest item = new BillItemRequest();
            item.setProductId("nonexistent");
            item.setWarehouseId(1L);
            item.setQuantity(1);

            BillRequest request = new BillRequest();
            request.setItems(List.of(item));
            request.setPaymentMethod(Sale.PaymentMethod.CASH);

            given(productRepository.findById("nonexistent")).willReturn(Optional.empty());

            assertThatThrownBy(() -> billingService.checkout(request))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("should handle discount larger than total gracefully (floor at 0)")
        void shouldFloorTotalAtZeroOnLargeDiscount() throws IOException {
            BillItemRequest item = new BillItemRequest();
            item.setProductId("prod-a");
            item.setWarehouseId(1L);
            item.setQuantity(1); // $29.99 + GST

            BillRequest request = new BillRequest();
            request.setItems(List.of(item));
            request.setDiscount(9999.0); // absurdly large discount
            request.setPaymentMethod(Sale.PaymentMethod.CASH);

            given(productRepository.findById("prod-a")).willReturn(Optional.of(productA));
            given(inventoryRepository.findByProductIdAndWarehouseId("prod-a", 1L))
                    .willReturn(Optional.of(inventoryA));
            given(saleRepository.save(any(Sale.class))).willAnswer(invocation -> {
                Sale s = invocation.getArgument(0);
                s.setId("3");
                s.setCreatedAt(LocalDateTime.now());
                return s;
            });
            given(invoiceItemRepository.saveAll(anyList())).willAnswer(i -> i.getArgument(0));

            BillResponse response = billingService.checkout(request);

            assertThat(response.getTotalAmount()).isEqualTo(0.0);
        }

        @Test
        @DisplayName("should publish billing event to RabbitMQ after checkout")
        void shouldPublishToRabbitMq() throws IOException {
            BillItemRequest item = new BillItemRequest();
            item.setProductId("prod-a");
            item.setWarehouseId(1L);
            item.setQuantity(1);

            BillRequest request = new BillRequest();
            request.setItems(List.of(item));
            request.setPaymentMethod(Sale.PaymentMethod.UPI);

            given(productRepository.findById("prod-a")).willReturn(Optional.of(productA));
            given(inventoryRepository.findByProductIdAndWarehouseId("prod-a", 1L))
                    .willReturn(Optional.of(inventoryA));
            given(saleRepository.save(any(Sale.class))).willAnswer(invocation -> {
                Sale s = invocation.getArgument(0);
                s.setId("4");
                s.setCreatedAt(LocalDateTime.now());
                return s;
            });
            given(invoiceItemRepository.saveAll(anyList())).willAnswer(i -> i.getArgument(0));

            billingService.checkout(request);

            then(rabbitTemplate).should().convertAndSend(eq("billing.events"), eq("4"));
        }
    }
}
