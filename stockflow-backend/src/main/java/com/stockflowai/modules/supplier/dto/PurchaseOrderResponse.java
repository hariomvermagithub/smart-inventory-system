package com.stockflowai.modules.supplier.dto;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderResponse {
    private Long id;
    private Long supplierId;
    private String supplierName;
    private String status;
    private LocalDateTime expectedDelivery;
    private Double totalCost;
    private LocalDateTime createdAt;
    private List<ItemResponse> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ItemResponse {
        private Long id;
        private String productId;
        private String productName;
        private String sku;
        private Integer quantity;
        private Double unitCost;
    }
}
