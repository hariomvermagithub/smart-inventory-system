package com.stockflowai.modules.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ProductRequest {
    @NotBlank(message = "Product name is required")
    private String name;

    @NotBlank(message = "SKU is required")
    private String sku;

    private String barcode;

    @NotNull(message = "Purchase price is required")
    private Double purchasePrice;

    @NotNull(message = "Selling price is required")
    private Double sellingPrice;

    private Double gstPercentage;

    private String imageUrl;

    private Long categoryId;

    private Long supplierId;

    private LocalDate expiryDate;
}
