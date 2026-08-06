package com.stockflowai.modules.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductResponse {
    private String id;
    private String name;
    private String sku;
    private String barcode;
    private String qrCode;
    private Double purchasePrice;
    private Double sellingPrice;
    private Double gstPercentage;
    private String imageUrl;
    private String categoryName;
    private Long categoryId;
    private String supplierName;
    private Long supplierId;
    private LocalDate expiryDate;
    private Integer totalStock;
}
