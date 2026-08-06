package com.stockflowai.modules.billing.dto;

import com.stockflowai.modules.billing.entity.Sale;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BillResponse {
    private String saleId;
    private String invoiceNumber;
    private Double totalAmount;
    private Double gstAmount;
    private Double discount;
    private Sale.PaymentMethod paymentMethod;
    private String pdfUrl;
    private LocalDateTime createdAt;
    private List<LineItemResponse> items;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LineItemResponse {
        private String productName;
        private String sku;
        private Integer quantity;
        private Double unitPrice;
        private Double gstPercentage;
        private Double gstAmount;
        private Double totalAmount;
    }
}
