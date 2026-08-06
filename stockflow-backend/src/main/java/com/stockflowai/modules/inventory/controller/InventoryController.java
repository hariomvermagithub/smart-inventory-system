package com.stockflowai.modules.inventory.controller;

import com.stockflowai.common.dto.ApiResponse;
import com.stockflowai.modules.inventory.dto.StockUpdateRequest;
import com.stockflowai.modules.inventory.entity.Inventory;
import com.stockflowai.modules.inventory.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/stock")
    public ResponseEntity<ApiResponse<List<Inventory>>> getAllInventory() {
        List<Inventory> inventoryList = inventoryService.getAllInventory();
        return ResponseEntity.ok(ApiResponse.success("Inventory stock levels fetched successfully", inventoryList));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<ApiResponse<List<Inventory>>> getLowStockItems() {
        List<Inventory> lowStockList = inventoryService.getLowStockItems();
        return ResponseEntity.ok(ApiResponse.success("Low stock inventory items fetched successfully", lowStockList));
    }

    @PostMapping({"/adjust/{productId}", "/product/{productId}/update-stock"})
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<Inventory>> adjustStock(
            @PathVariable String productId,
            @Valid @RequestBody StockUpdateRequest request) {
        Inventory updatedInventory = inventoryService.updateStock(productId, request);
        return ResponseEntity.ok(ApiResponse.success("Stock level updated successfully", updatedInventory));
    }
}
