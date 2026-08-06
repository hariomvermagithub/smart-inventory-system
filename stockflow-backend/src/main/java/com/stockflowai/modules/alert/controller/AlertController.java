package com.stockflowai.modules.alert.controller;

import com.stockflowai.common.dto.ApiResponse;
import com.stockflowai.modules.alert.entity.Alert;
import com.stockflowai.modules.alert.service.AlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @GetMapping("/unread")
    public ResponseEntity<ApiResponse<List<Alert>>> getUnreadAlerts() {
        List<Alert> alerts = alertService.getUnreadAlerts();
        return ResponseEntity.ok(ApiResponse.success("Unread alerts fetched successfully", alerts));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<ApiResponse<List<Alert>>> getAlertsByProduct(@PathVariable String productId) {
        List<Alert> alerts = alertService.getAlertsByProduct(productId);
        return ResponseEntity.ok(ApiResponse.success("Product alerts fetched successfully", alerts));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Alert>> markAsRead(@PathVariable Long id) {
        Alert alert = alertService.markAsRead(id);
        return ResponseEntity.ok(ApiResponse.success("Alert marked as read successfully", alert));
    }

    @PutMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead() {
        alertService.markAllAsRead();
        return ResponseEntity.ok(ApiResponse.success("All alerts marked as read successfully"));
    }
}
