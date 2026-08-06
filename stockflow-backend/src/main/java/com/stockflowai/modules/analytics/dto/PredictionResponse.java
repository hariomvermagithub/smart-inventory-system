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
public class PredictionResponse {
    private String productId;
    private String productName;
    private String sku;
    private Double currentStock;
    private Double predictedDemand;
    private Double confidenceScore;
    private String recommendation;
    private List<ForecastPoint> forecastTimeline;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ForecastPoint {
        private String date;
        private Double predictedVolume;
    }
}
