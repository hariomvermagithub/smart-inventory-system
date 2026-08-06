package com.stockflowai.modules.analytics.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SalesAnalyticsResponse {
    private Double totalRevenue;
    private Double totalTax;
    private Double totalDiscount;
    private Long totalOrders;
    private List<DailyMetric> salesChart;
    private List<ProductPopularity> topSellingProducts;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DailyMetric {
        private String date; // yyyy-MM-dd
        private Double revenue;
        private Long count;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ProductPopularity {
        private String productName;
        private String sku;
        private Long unitsSold;
        private Double salesRevenue;
    }
}
