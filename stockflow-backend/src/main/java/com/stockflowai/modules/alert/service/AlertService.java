package com.stockflowai.modules.alert.service;

import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.modules.alert.entity.Alert;
import com.stockflowai.modules.alert.repository.AlertRepository;
import com.stockflowai.modules.product.entity.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;

    @Transactional(readOnly = true)
    public List<Alert> getUnreadAlerts() {
        return alertRepository.findByIsReadFalseOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Alert> getAlertsByProduct(String productId) {
        return alertRepository.findByProductIdOrderByCreatedAtDesc(productId);
    }

    @Transactional
    public Alert markAsRead(Long id) {
        Alert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert", "id", id));
        alert.setRead(true);
        return alertRepository.save(alert);
    }

    @Transactional
    public void markAllAsRead() {
        List<Alert> unread = alertRepository.findByIsReadFalseOrderByCreatedAtDesc();
        unread.forEach(alert -> alert.setRead(true));
        alertRepository.saveAll(unread);
    }

    @Transactional
    public Alert createAlert(Alert.AlertType type, String message, Product product, Alert.Severity severity) {
        Alert alert = Alert.builder()
                .type(type)
                .message(message)
                .product(product)
                .severity(severity)
                .isRead(false)
                .build();
        return alertRepository.save(alert);
    }
}
