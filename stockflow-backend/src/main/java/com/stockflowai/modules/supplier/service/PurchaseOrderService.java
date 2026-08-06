package com.stockflowai.modules.supplier.service;

import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.common.exception.BadRequestException;
import com.stockflowai.modules.inventory.dto.StockUpdateRequest;
import com.stockflowai.modules.inventory.service.InventoryService;
import com.stockflowai.modules.supplier.dto.PurchaseOrderRequest;
import com.stockflowai.modules.supplier.dto.PurchaseOrderResponse;
import com.stockflowai.modules.supplier.entity.PurchaseOrder;
import com.stockflowai.modules.supplier.entity.PurchaseOrderItem;
import com.stockflowai.modules.supplier.entity.Supplier;
import com.stockflowai.modules.supplier.repository.PurchaseOrderRepository;
import com.stockflowai.modules.supplier.repository.PurchaseOrderItemRepository;
import com.stockflowai.modules.supplier.repository.SupplierRepository;
import com.stockflowai.modules.product.entity.Product;
import com.stockflowai.modules.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    // Route all inventory mutations through InventoryService to keep module boundaries clean
    private final InventoryService inventoryService;

    // Central warehouse ID for PO delivery restocking.
    // TODO: wire up warehouse selection when multi-warehouse UI is implemented.
    private static final long DEFAULT_WAREHOUSE_ID = 1L;

    @Transactional(readOnly = true)
    public List<PurchaseOrderResponse> getAllPurchaseOrders() {
        return purchaseOrderRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getPurchaseOrderById(Long id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", "id", id));
        return mapToResponse(po);
    }

    @Transactional
    public PurchaseOrderResponse createPurchaseOrder(PurchaseOrderRequest request) {
        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", request.getSupplierId()));

        // Compute totalCost and build items BEFORE the first (and only) save
        double totalCost = 0.0;
        List<PurchaseOrderItem> orderItems = new ArrayList<>();

        for (PurchaseOrderRequest.ItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "id", itemReq.getProductId()));

            double itemCost = itemReq.getQuantity() * itemReq.getUnitCost();
            totalCost += itemCost;

            orderItems.add(PurchaseOrderItem.builder()
                    .product(product)
                    .quantity(itemReq.getQuantity())
                    .unitCost(itemReq.getUnitCost())
                    .build());
        }

        // Single save — totalCost is already computed
        PurchaseOrder po = PurchaseOrder.builder()
                .supplier(supplier)
                .status(PurchaseOrder.OrderStatus.PENDING)
                .expectedDelivery(request.getExpectedDelivery())
                .totalCost(totalCost)
                .build();

        PurchaseOrder savedPo = purchaseOrderRepository.save(po);

        // Link items to the saved PO and persist
        orderItems.forEach(item -> item.setPurchaseOrder(savedPo));
        purchaseOrderItemRepository.saveAll(orderItems);

        return mapToResponse(savedPo);
    }

    @Transactional
    public PurchaseOrderResponse updateOrderStatus(Long id, PurchaseOrder.OrderStatus status) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", "id", id));

        PurchaseOrder.OrderStatus oldStatus = po.getStatus();
        if (oldStatus == status) {
            return mapToResponse(po);
        }

        if (oldStatus == PurchaseOrder.OrderStatus.DELIVERED || oldStatus == PurchaseOrder.OrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot change status of a completed/cancelled purchase order.");
        }

        po.setStatus(status);
        PurchaseOrder updatedPo = purchaseOrderRepository.save(po);

        // If transitioning to DELIVERED, restock inventory via InventoryService
        if (status == PurchaseOrder.OrderStatus.DELIVERED) {
            restockInventory(updatedPo);
        }

        return mapToResponse(updatedPo);
    }

    private void restockInventory(PurchaseOrder po) {
        List<PurchaseOrderItem> items = purchaseOrderItemRepository.findByPurchaseOrderId(po.getId());

        for (PurchaseOrderItem item : items) {
            // Delegate to InventoryService — keeps Inventory module boundary intact
            StockUpdateRequest stockRequest = new StockUpdateRequest();
            stockRequest.setWarehouseId(DEFAULT_WAREHOUSE_ID);
            stockRequest.setQuantity(item.getQuantity());
            stockRequest.setBatchNumber("PO-BATCH-" + po.getId());
            stockRequest.setReason("Purchase Order Restock: #" + po.getId());

            try {
                inventoryService.updateStock(item.getProduct().getId(), stockRequest);
                log.info("Restocked {} units for product {} from PO #{}",
                        item.getQuantity(), item.getProduct().getSku(), po.getId());
            } catch (Exception e) {
                log.error("Failed to restock product {} from PO #{}: {}",
                        item.getProduct().getSku(), po.getId(), e.getMessage());
            }
        }
    }

    private PurchaseOrderResponse mapToResponse(PurchaseOrder po) {
        List<PurchaseOrderItem> items = purchaseOrderItemRepository.findByPurchaseOrderId(po.getId());
        List<PurchaseOrderResponse.ItemResponse> itemResponses = items.stream()
                .map(item -> PurchaseOrderResponse.ItemResponse.builder()
                        .id(item.getId())
                        .productId(item.getProduct().getId())
                        .productName(item.getProduct().getName())
                        .sku(item.getProduct().getSku())
                        .quantity(item.getQuantity())
                        .unitCost(item.getUnitCost())
                        .build())
                .collect(Collectors.toList());

        return PurchaseOrderResponse.builder()
                .id(po.getId())
                .supplierId(po.getSupplier().getId())
                .supplierName(po.getSupplier().getCompanyName())
                .status(po.getStatus().name())
                .expectedDelivery(po.getExpectedDelivery())
                .totalCost(po.getTotalCost())
                .createdAt(po.getCreatedAt())
                .items(itemResponses)
                .build();
    }
}
