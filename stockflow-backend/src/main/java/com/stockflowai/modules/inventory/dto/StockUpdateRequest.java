package com.stockflowai.modules.inventory.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StockUpdateRequest {
    @NotNull(message = "Warehouse ID is required")
    private Long warehouseId;

    @NotNull(message = "Adjustment quantity is required")
    private Integer quantity; // positive for restock/returns, negative for audits/write-offs

    private String batchNumber;

    private String reason; // e.g. "RESTOCK", "DAMAGE_WRITE_OFF", "AUDIT_ADJUSTMENT"
}
