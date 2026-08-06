package com.stockflowai.modules.supplier.controller;

import com.stockflowai.common.dto.ApiResponse;
import com.stockflowai.modules.supplier.dto.PurchaseOrderRequest;
import com.stockflowai.modules.supplier.dto.PurchaseOrderResponse;
import com.stockflowai.modules.supplier.entity.PurchaseOrder;
import com.stockflowai.modules.supplier.service.PurchaseOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchase-orders")
@RequiredArgsConstructor
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<PurchaseOrderResponse>>> getAllPurchaseOrders() {
        List<PurchaseOrderResponse> orders = purchaseOrderService.getAllPurchaseOrders();
        return ResponseEntity.ok(ApiResponse.success("Purchase orders fetched successfully", orders));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> getPurchaseOrderById(@PathVariable Long id) {
        PurchaseOrderResponse order = purchaseOrderService.getPurchaseOrderById(id);
        return ResponseEntity.ok(ApiResponse.success("Purchase order fetched successfully", order));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> createPurchaseOrder(
            @Valid @RequestBody PurchaseOrderRequest request) {
        PurchaseOrderResponse order = purchaseOrderService.createPurchaseOrder(request);
        return ResponseEntity.ok(ApiResponse.success("Purchase order created successfully", order));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> updateOrderStatus(
            @PathVariable Long id,
            @RequestParam PurchaseOrder.OrderStatus status) {
        PurchaseOrderResponse order = purchaseOrderService.updateOrderStatus(id, status);
        return ResponseEntity.ok(ApiResponse.success("Purchase order status updated successfully", order));
    }
}
