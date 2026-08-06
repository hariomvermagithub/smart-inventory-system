package com.stockflowai.modules.supplier.service;

import com.stockflowai.common.exception.BadRequestException;
import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.modules.inventory.entity.Inventory;
import com.stockflowai.modules.inventory.entity.StockHistory;
import com.stockflowai.modules.inventory.entity.Warehouse;
import com.stockflowai.modules.inventory.repository.InventoryRepository;
import com.stockflowai.modules.inventory.repository.StockHistoryRepository;
import com.stockflowai.modules.inventory.repository.WarehouseRepository;
import com.stockflowai.modules.product.entity.Product;
import com.stockflowai.modules.product.repository.ProductRepository;
import com.stockflowai.modules.supplier.dto.PurchaseOrderRequest;
import com.stockflowai.modules.supplier.dto.PurchaseOrderResponse;
import com.stockflowai.modules.supplier.entity.PurchaseOrder;
import com.stockflowai.modules.supplier.entity.PurchaseOrderItem;
import com.stockflowai.modules.supplier.entity.Supplier;
import com.stockflowai.modules.supplier.repository.PurchaseOrderItemRepository;
import com.stockflowai.modules.supplier.repository.PurchaseOrderRepository;
import com.stockflowai.modules.supplier.repository.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PurchaseOrderService Unit Tests")
class PurchaseOrderServiceTest {

    @Mock private PurchaseOrderRepository purchaseOrderRepository;
    @Mock private PurchaseOrderItemRepository purchaseOrderItemRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private ProductRepository productRepository;
    @Mock private com.stockflowai.modules.inventory.service.InventoryService inventoryService;

    @InjectMocks
    private PurchaseOrderService purchaseOrderService;

    private Supplier testSupplier;
    private Product testProduct;
    private PurchaseOrder testPo;
    private PurchaseOrderItem testPoItem;
    private Warehouse testWarehouse;

    @BeforeEach
    void setUp() {
        testSupplier = Supplier.builder()
                .id(1L)
                .companyName("Supply Co")
                .build();

        testProduct = Product.builder()
                .id("prod-1")
                .name("Notebook")
                .sku("MISC-NB01")
                .build();

        testPo = PurchaseOrder.builder()
                .id(100L)
                .supplier(testSupplier)
                .status(PurchaseOrder.OrderStatus.PENDING)
                .expectedDelivery(LocalDateTime.now().plusDays(5))
                .totalCost(150.0)
                .build();

        testPoItem = PurchaseOrderItem.builder()
                .id(10L)
                .purchaseOrder(testPo)
                .product(testProduct)
                .quantity(10)
                .unitCost(15.0)
                .build();

        testWarehouse = Warehouse.builder()
                .id(1L)
                .name("Central Warehouse A")
                .build();
    }

    @Nested
    @DisplayName("getAllPurchaseOrders()")
    class GetAllPurchaseOrders {
        @Test
        @DisplayName("should return a list of PurchaseOrderResponses")
        void shouldReturnAllOrders() {
            given(purchaseOrderRepository.findAll()).willReturn(List.of(testPo));
            given(purchaseOrderItemRepository.findByPurchaseOrderId(100L)).willReturn(List.of(testPoItem));

            List<PurchaseOrderResponse> result = purchaseOrderService.getAllPurchaseOrders();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getSupplierName()).isEqualTo("Supply Co");
            assertThat(result.get(0).getItems()).hasSize(1);
            assertThat(result.get(0).getItems().get(0).getProductName()).isEqualTo("Notebook");
        }
    }

    @Nested
    @DisplayName("getPurchaseOrderById()")
    class GetPurchaseOrderById {
        @Test
        @DisplayName("should return PurchaseOrderResponse when order exists")
        void shouldReturnOrderWhenExists() {
            given(purchaseOrderRepository.findById(100L)).willReturn(Optional.of(testPo));
            given(purchaseOrderItemRepository.findByPurchaseOrderId(100L)).willReturn(List.of(testPoItem));

            PurchaseOrderResponse result = purchaseOrderService.getPurchaseOrderById(100L);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(100L);
            assertThat(result.getItems()).hasSize(1);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when order does not exist")
        void shouldThrowWhenNotFound() {
            given(purchaseOrderRepository.findById(999L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> purchaseOrderService.getPurchaseOrderById(999L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("createPurchaseOrder()")
    class CreatePurchaseOrder {
        @Test
        @DisplayName("should create and save purchase order successfully")
        void shouldCreatePurchaseOrder() {
            given(supplierRepository.findById(1L)).willReturn(Optional.of(testSupplier));
            given(productRepository.findById("prod-1")).willReturn(Optional.of(testProduct));
            given(purchaseOrderRepository.save(any(PurchaseOrder.class))).willAnswer(inv -> {
                PurchaseOrder p = inv.getArgument(0);
                if (p.getId() == null) {
                    p.setId(100L);
                }
                return p;
            });
            given(purchaseOrderItemRepository.saveAll(anyList())).willAnswer(inv -> inv.getArgument(0));

            PurchaseOrderRequest.ItemRequest itemReq = new PurchaseOrderRequest.ItemRequest();
            itemReq.setProductId("prod-1");
            itemReq.setQuantity(10);
            itemReq.setUnitCost(15.0);

            PurchaseOrderRequest request = new PurchaseOrderRequest();
            request.setSupplierId(1L);
            request.setExpectedDelivery(LocalDateTime.now().plusDays(2));
            request.setItems(List.of(itemReq));

            PurchaseOrderResponse response = purchaseOrderService.createPurchaseOrder(request);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(100L);
            assertThat(response.getTotalCost()).isEqualTo(150.0);
            assertThat(response.getStatus()).isEqualTo("PENDING");

            then(purchaseOrderRepository).should().save(any(PurchaseOrder.class));
            then(purchaseOrderItemRepository).should().saveAll(anyList());
        }
    }

    @Nested
    @DisplayName("updateOrderStatus()")
    class UpdateOrderStatus {
        @Test
        @DisplayName("should do nothing and return response when status is unchanged")
        void shouldNotChangeWhenStatusIsSame() {
            given(purchaseOrderRepository.findById(100L)).willReturn(Optional.of(testPo));

            PurchaseOrderResponse response = purchaseOrderService.updateOrderStatus(100L, PurchaseOrder.OrderStatus.PENDING);

            assertThat(response.getStatus()).isEqualTo("PENDING");
            then(purchaseOrderRepository).should(never()).save(any());
        }

        @Test
        @DisplayName("should throw BadRequestException when changing status of completed/cancelled order")
        void shouldThrowOnCompletedOrCancelled() {
            testPo.setStatus(PurchaseOrder.OrderStatus.DELIVERED);
            given(purchaseOrderRepository.findById(100L)).willReturn(Optional.of(testPo));

            assertThatThrownBy(() -> purchaseOrderService.updateOrderStatus(100L, PurchaseOrder.OrderStatus.SHIPPED))
                    .isInstanceOf(BadRequestException.class);
        }

        @Test
        @DisplayName("should transition status to SHIPPED successfully")
        void shouldTransitionToShipped() {
            given(purchaseOrderRepository.findById(100L)).willReturn(Optional.of(testPo));
            given(purchaseOrderRepository.save(any(PurchaseOrder.class))).willAnswer(inv -> inv.getArgument(0));

            PurchaseOrderResponse response = purchaseOrderService.updateOrderStatus(100L, PurchaseOrder.OrderStatus.SHIPPED);

            assertThat(response.getStatus()).isEqualTo("SHIPPED");
            then(purchaseOrderRepository).should().save(testPo);
            then(inventoryService).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("should transition to DELIVERED and restock inventory")
        void shouldTransitionToDeliveredAndRestock() {
            given(purchaseOrderRepository.findById(100L)).willReturn(Optional.of(testPo));
            given(purchaseOrderRepository.save(any(PurchaseOrder.class))).willAnswer(inv -> inv.getArgument(0));
            given(purchaseOrderItemRepository.findByPurchaseOrderId(100L)).willReturn(List.of(testPoItem));

            PurchaseOrderResponse response = purchaseOrderService.updateOrderStatus(100L, PurchaseOrder.OrderStatus.DELIVERED);

            assertThat(response.getStatus()).isEqualTo("DELIVERED");

            org.mockito.ArgumentCaptor<com.stockflowai.modules.inventory.dto.StockUpdateRequest> captor =
                    org.mockito.ArgumentCaptor.forClass(com.stockflowai.modules.inventory.dto.StockUpdateRequest.class);

            then(inventoryService).should().updateStock(org.mockito.ArgumentMatchers.eq("prod-1"), captor.capture());
            com.stockflowai.modules.inventory.dto.StockUpdateRequest stockRequest = captor.getValue();
            assertThat(stockRequest.getQuantity()).isEqualTo(10);
            assertThat(stockRequest.getWarehouseId()).isEqualTo(1L);
            assertThat(stockRequest.getBatchNumber()).isEqualTo("PO-BATCH-100");
            assertThat(stockRequest.getReason()).contains("Purchase Order Restock: #100");
        }
    }
}
