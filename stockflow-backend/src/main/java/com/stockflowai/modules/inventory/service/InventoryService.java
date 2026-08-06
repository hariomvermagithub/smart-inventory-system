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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final StockHistoryRepository stockHistoryRepository;
    private final AlertRepository alertRepository;
    private final RabbitTemplate rabbitTemplate;

    @Transactional(readOnly = true)
    public List<Inventory> getAllInventory() {
        return inventoryRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Inventory> getLowStockItems() {
        return inventoryRepository.findLowStockItems();
    }

    @Transactional
    public Inventory updateStock(String productId, StockUpdateRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        Warehouse warehouse = warehouseRepository.findById(request.getWarehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse", "id", request.getWarehouseId()));

        Inventory inventory = inventoryRepository.findByProductIdAndWarehouseId(productId, request.getWarehouseId())
                .orElse(Inventory.builder()
                        .product(product)
                        .warehouse(warehouse)
                        .quantity(0)
                        .minStockLevel(10)
                        .build());

        int previousQty = inventory.getQuantity();
        int newQty = previousQty + request.getQuantity();
        
        if (newQty < 0) {
            newQty = 0; // Prevent negative stock levels
        }

        inventory.setQuantity(newQty);
        if (request.getBatchNumber() != null) {
            inventory.setBatchNumber(request.getBatchNumber());
        }
        if (request.getQuantity() > 0) {
            inventory.setLastRestocked(LocalDateTime.now());
        }

        Inventory saved = inventoryRepository.save(inventory);

        // Record stock adjustment history
        String username = SecurityContextHolder.getContext().getAuthentication() != null ? 
                SecurityContextHolder.getContext().getAuthentication().getName() : "SYSTEM";

        StockHistory history = StockHistory.builder()
                .product(product)
                .previousQty(previousQty)
                .newQty(newQty)
                .changeType(request.getQuantity() > 0 ? StockHistory.ChangeType.RESTOCK : StockHistory.ChangeType.ADJUSTMENT)
                .changedBy(username)
                .notes(request.getReason() != null ? request.getReason() : "Manual stock update")
                .build();
        stockHistoryRepository.save(history);

        // Check for Low Stock Warning
        checkAndTriggerLowStockAlert(saved);

        // Broadcast stock update via RabbitMQ for real-time Sync
        try {
            rabbitTemplate.convertAndSend("stock.updates", saved.getId().toString());
        } catch (Exception e) {
            log.error("Failed to broadcast stock update message to queue", e);
        }

        return saved;
    }

    private void checkAndTriggerLowStockAlert(Inventory inventory) {
        if (inventory.getQuantity() <= inventory.getMinStockLevel()) {
            String message = String.format("Stock level for product %s (%s) is low in warehouse %s. Current: %d, Min: %d",
                    inventory.getProduct().getName(),
                    inventory.getProduct().getSku(),
                    inventory.getWarehouse().getName(),
                    inventory.getQuantity(),
                    inventory.getMinStockLevel());

            Alert alert = Alert.builder()
                    .type(Alert.AlertType.LOW_STOCK)
                    .message(message)
                    .product(inventory.getProduct())
                    .severity(Alert.Severity.WARNING)
                    .isRead(false)
                    .build();

            Alert savedAlert = alertRepository.save(alert);
            log.warn("LOW STOCK TRIGGERED: {}", message);

            // Broadcast alert over RabbitMQ to real-time WebSocket channel
            try {
                rabbitTemplate.convertAndSend("stock.alerts", savedAlert.getId().toString());
            } catch (Exception e) {
                log.error("Failed to broadcast alert to queue", e);
            }
        }
    }
}
