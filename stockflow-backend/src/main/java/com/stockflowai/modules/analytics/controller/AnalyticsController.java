package com.stockflowai.modules.analytics.controller;

import com.stockflowai.common.dto.ApiResponse;
import com.stockflowai.modules.analytics.dto.PredictionResponse;
import com.stockflowai.modules.analytics.dto.SalesAnalyticsResponse;
import com.stockflowai.modules.analytics.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/sales")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'STAFF', 'CASHIER')")
    public ResponseEntity<ApiResponse<SalesAnalyticsResponse>> getSalesAnalytics() {
        SalesAnalyticsResponse response = analyticsService.getSalesAnalytics();
        return ResponseEntity.ok(ApiResponse.success("Sales analytics fetched successfully", response));
    }

    @GetMapping("/predict/{productId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'STAFF', 'CASHIER')")
    public ResponseEntity<ApiResponse<PredictionResponse>> getProductPrediction(@PathVariable String productId) {
        PredictionResponse response = analyticsService.getProductPrediction(productId);
        return ResponseEntity.ok(ApiResponse.success("Product forecasting metrics fetched successfully", response));
    }
}
