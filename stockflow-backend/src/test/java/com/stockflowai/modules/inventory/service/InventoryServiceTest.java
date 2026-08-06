package com.stockflowai.modules.inventory.service;

import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.modules.alert.entity.Alert;
import com.stockflowai.modules.alert.repository.AlertRepository;
import com.stockflowai.modules.inventory.dto.StockUpdateRequest;
import com.stockflowai.modules.inventory.entity.Inventory;
import com.stockflowai.modules.inventory.entity.StockHistory;
import com.stockflowai.modules.inventory.entity.Warehouse;
import com.stockflowai.modules.inventory.repository.InventoryRepository;
import com.stockflowai.modules.inventory.repository.StockHistoryRepository;
import com.stockflowai.modules.inventory.repository.WarehouseRepository;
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

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("InventoryService Unit Tests")
class InventoryServiceTest {

    @Mock private InventoryRepository inventoryRepository;
    @Mock private ProductRepository productRepository;
    @Mock private WarehouseRepository warehouseRepository;
    @Mock private StockHistoryRepository stockHistoryRepository;
    @Mock private AlertRepository alertRepository;
    @Mock private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private InventoryService inventoryService;

    private Product testProduct;
    private Warehouse testWarehouse;
    private Inventory testInventory;

    @BeforeEach
    void setUp() {
        testProduct = Product.builder()
                .id("prod-123")
                .name("Office Chair")
                .sku("FURN-OC001")
                .build();

        testWarehouse = Warehouse.builder()
                .id(1L)
                .name("Central Warehouse")
                .build();

        testInventory = Inventory.builder()
                .id(10L)
                .product(testProduct)
                .warehouse(testWarehouse)
                .quantity(50)
                .minStockLevel(10)
                .build();

        // Clear security context by default
        SecurityContextHolder.clearContext();
    }

    @Nested
    @DisplayName("getAllInventory()")
    class GetAllInventory {
        @Test
        @DisplayName("should return all inventory items")
        void shouldReturnAllInventory() {
            given(inventoryRepository.findAll()).willReturn(List.of(testInventory));

            List<Inventory> result = inventoryService.getAllInventory();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getProduct().getName()).isEqualTo("Office Chair");
            then(inventoryRepository).should().findAll();
        }
    }

    @Nested
    @DisplayName("getLowStockItems()")
    class GetLowStockItems {
        @Test
        @DisplayName("should return low stock inventory items")
        void shouldReturnLowStockItems() {
            given(inventoryRepository.findLowStockItems()).willReturn(List.of(testInventory));

            List<Inventory> result = inventoryService.getLowStockItems();

            assertThat(result).hasSize(1);
            then(inventoryRepository).should().findLowStockItems();
        }
    }

    @Nested
    @DisplayName("updateStock()")
    class UpdateStock {

        @Test
        @DisplayName("should throw ResourceNotFoundException when product does not exist")
        void shouldThrowWhenProductNotFound() {
            given(productRepository.findById("nonexistent")).willReturn(Optional.empty());

            StockUpdateRequest request = new StockUpdateRequest();
            request.setWarehouseId(1L);
            request.setQuantity(5);

            assertThatThrownBy(() -> inventoryService.updateStock("nonexistent", request))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Product not found");
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when warehouse does not exist")
        void shouldThrowWhenWarehouseNotFound() {
            given(productRepository.findById("prod-123")).willReturn(Optional.of(testProduct));
            given(warehouseRepository.findById(99L)).willReturn(Optional.empty());

            StockUpdateRequest request = new StockUpdateRequest();
            request.setWarehouseId(99L);
            request.setQuantity(5);

            assertThatThrownBy(() -> inventoryService.updateStock("prod-123", request))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Warehouse not found");
        }

        @Test
        @DisplayName("should initialize new inventory item when it does not exist and perform restock")
        void shouldCreateNewInventoryOnRestock() {
            given(productRepository.findById("prod-123")).willReturn(Optional.of(testProduct));
            given(warehouseRepository.findById(1L)).willReturn(Optional.of(testWarehouse));
            given(inventoryRepository.findByProductIdAndWarehouseId("prod-123", 1L))
                    .willReturn(Optional.empty());

            StockUpdateRequest request = new StockUpdateRequest();
            request.setWarehouseId(1L);
            request.setQuantity(15);
            request.setBatchNumber("BATCH-A");
            request.setReason("Initial Stock");

            given(inventoryRepository.save(any(Inventory.class))).willAnswer(inv -> {
                Inventory saved = inv.getArgument(0);
                saved.setId(100L);
                return saved;
            });

            Inventory result = inventoryService.updateStock("prod-123", request);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(100L);
            assertThat(result.getQuantity()).isEqualTo(15);
            assertThat(result.getBatchNumber()).isEqualTo("BATCH-A");
            assertThat(result.getLastRestocked()).isNotNull();

            // Verify stock history was saved with RESTOCK change type
            then(stockHistoryRepository).should().save(argThat(history -> 
                history.getProduct().equals(testProduct) &&
                history.getPreviousQty() == 0 &&
                history.getNewQty() == 15 &&
                history.getChangeType() == StockHistory.ChangeType.RESTOCK &&
                history.getNotes().equals("Initial Stock") &&
                history.getChangedBy().equals("SYSTEM")
            ));

            // Verify RabbitMQ update broadcast
            then(rabbitTemplate).should().convertAndSend("stock.updates", "100");
        }

        @Test
        @DisplayName("should update existing inventory item and support custom user session")
        void shouldUpdateExistingInventoryWithUser() {
            // Setup security context
            SecurityContext securityContext = mock(SecurityContext.class);
            Authentication authentication = mock(Authentication.class);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("admin-user");
            SecurityContextHolder.setContext(securityContext);

            given(productRepository.findById("prod-123")).willReturn(Optional.of(testProduct));
            given(warehouseRepository.findById(1L)).willReturn(Optional.of(testWarehouse));
            given(inventoryRepository.findByProductIdAndWarehouseId("prod-123", 1L))
                    .willReturn(Optional.of(testInventory));

            StockUpdateRequest request = new StockUpdateRequest();
            request.setWarehouseId(1L);
            request.setQuantity(-10); // Deduct 10
            request.setReason("Audit correction");

            given(inventoryRepository.save(any(Inventory.class))).willAnswer(inv -> inv.getArgument(0));

            Inventory result = inventoryService.updateStock("prod-123", request);

            assertThat(result.getQuantity()).isEqualTo(40);
            assertThat(result.getLastRestocked()).isNull(); // Not restocked since quantity < 0

            // Verify history was saved with ADJUSTMENT and changedBy "admin-user"
            then(stockHistoryRepository).should().save(argThat(history ->
                history.getPreviousQty() == 50 &&
                history.getNewQty() == 40 &&
                history.getChangeType() == StockHistory.ChangeType.ADJUSTMENT &&
                history.getChangedBy().equals("admin-user")
            ));

            then(rabbitTemplate).should().convertAndSend("stock.updates", "10");
        }

        @Test
        @DisplayName("should prevent negative stock levels by flooring at 0")
        void shouldFloorStockAtZero() {
            given(productRepository.findById("prod-123")).willReturn(Optional.of(testProduct));
            given(warehouseRepository.findById(1L)).willReturn(Optional.of(testWarehouse));
            given(inventoryRepository.findByProductIdAndWarehouseId("prod-123", 1L))
                    .willReturn(Optional.of(testInventory));

            StockUpdateRequest request = new StockUpdateRequest();
            request.setWarehouseId(1L);
            request.setQuantity(-100); // 50 - 100 = -50 -> floor to 0
            request.setReason("Mass Write-off");

            given(inventoryRepository.save(any(Inventory.class))).willAnswer(inv -> inv.getArgument(0));

            Inventory result = inventoryService.updateStock("prod-123", request);

            assertThat(result.getQuantity()).isEqualTo(0);

            // History should register 0 as newQty
            then(stockHistoryRepository).should().save(argThat(history ->
                history.getPreviousQty() == 50 &&
                history.getNewQty() == 0
            ));
        }

        @Test
        @DisplayName("should trigger low stock alert and broadcast notification when quantity falls below min stock level")
        void shouldTriggerLowStockAlert() {
            given(productRepository.findById("prod-123")).willReturn(Optional.of(testProduct));
            given(warehouseRepository.findById(1L)).willReturn(Optional.of(testWarehouse));
            given(inventoryRepository.findByProductIdAndWarehouseId("prod-123", 1L))
                    .willReturn(Optional.of(testInventory));

            StockUpdateRequest request = new StockUpdateRequest();
            request.setWarehouseId(1L);
            request.setQuantity(-45); // 50 - 45 = 5 (<= minStockLevel 10)

            given(inventoryRepository.save(any(Inventory.class))).willAnswer(inv -> inv.getArgument(0));
            given(alertRepository.save(any(Alert.class))).willAnswer(invocation -> {
                Alert a = invocation.getArgument(0);
                a.setId(999L);
                return a;
            });

            inventoryService.updateStock("prod-123", request);

            // Verify low stock alert was saved
            then(alertRepository).should().save(argThat(alert ->
                alert.getType() == Alert.AlertType.LOW_STOCK &&
                alert.getSeverity() == Alert.Severity.WARNING &&
                alert.getProduct().equals(testProduct) &&
                alert.getMessage().contains("Current: 5, Min: 10")
            ));

            // Verify alert broadcast via RabbitMQ
            then(rabbitTemplate).should().convertAndSend("stock.alerts", "999");
        }

        @Test
        @DisplayName("should handle RabbitMQ exceptions gracefully without failing transaction")
        void shouldHandleRabbitMqExceptionsGracefully() {
            given(productRepository.findById("prod-123")).willReturn(Optional.of(testProduct));
            given(warehouseRepository.findById(1L)).willReturn(Optional.of(testWarehouse));
            given(inventoryRepository.findByProductIdAndWarehouseId("prod-123", 1L))
                    .willReturn(Optional.of(testInventory));

            StockUpdateRequest request = new StockUpdateRequest();
            request.setWarehouseId(1L);
            request.setQuantity(5);

            given(inventoryRepository.save(any(Inventory.class))).willAnswer(inv -> inv.getArgument(0));
            // Force RabbitMQ to throw exception
            doThrow(new RuntimeException("RabbitMQ connection refused"))
                    .when(rabbitTemplate).convertAndSend(anyString(), anyString());

            // Execution should complete successfully even if RabbitMQ throws exception
            Inventory result = inventoryService.updateStock("prod-123", request);

            assertThat(result.getQuantity()).isEqualTo(55);
            then(inventoryRepository).should().save(any(Inventory.class));
            then(stockHistoryRepository).should().save(any(StockHistory.class));
        }
    }
}
