package com.stockflowai.modules.alert.service;

import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.modules.alert.entity.Alert;
import com.stockflowai.modules.alert.repository.AlertRepository;
import com.stockflowai.modules.product.entity.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
@DisplayName("AlertService Unit Tests")
class AlertServiceTest {

    @Mock
    private AlertRepository alertRepository;

    @InjectMocks
    private AlertService alertService;

    private Alert unreadAlert;
    private Alert readAlert;
    private Product testProduct;

    @BeforeEach
    void setUp() {
        testProduct = Product.builder()
                .id("prod-999")
                .name("Keyboard")
                .build();

        unreadAlert = Alert.builder()
                .id(1L)
                .type(Alert.AlertType.LOW_STOCK)
                .message("Low stock on Keyboard")
                .product(testProduct)
                .severity(Alert.Severity.WARNING)
                .isRead(false)
                .build();

        readAlert = Alert.builder()
                .id(2L)
                .type(Alert.AlertType.EXPIRY_WARNING)
                .message("Expired soon")
                .product(testProduct)
                .severity(Alert.Severity.CRITICAL)
                .isRead(true)
                .build();
    }

    @Nested
    @DisplayName("getUnreadAlerts()")
    class GetUnreadAlerts {
        @Test
        @DisplayName("should return only unread alerts")
        void shouldReturnUnreadAlerts() {
            given(alertRepository.findByIsReadFalseOrderByCreatedAtDesc()).willReturn(List.of(unreadAlert));

            List<Alert> result = alertService.getUnreadAlerts();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).isRead()).isFalse();
            then(alertRepository).should().findByIsReadFalseOrderByCreatedAtDesc();
        }
    }

    @Nested
    @DisplayName("getAlertsByProduct()")
    class GetAlertsByProduct {
        @Test
        @DisplayName("should return all alerts related to product ID")
        void shouldReturnAlertsByProduct() {
            given(alertRepository.findByProductIdOrderByCreatedAtDesc("prod-999"))
                    .willReturn(List.of(unreadAlert, readAlert));

            List<Alert> result = alertService.getAlertsByProduct("prod-999");

            assertThat(result).hasSize(2);
            then(alertRepository).should().findByProductIdOrderByCreatedAtDesc("prod-999");
        }
    }

    @Nested
    @DisplayName("markAsRead()")
    class MarkAsRead {
        @Test
        @DisplayName("should change status and save when alert exists")
        void shouldMarkAsReadWhenExists() {
            given(alertRepository.findById(1L)).willReturn(Optional.of(unreadAlert));
            given(alertRepository.save(any(Alert.class))).willAnswer(inv -> inv.getArgument(0));

            Alert result = alertService.markAsRead(1L);

            assertThat(result.isRead()).isTrue();
            then(alertRepository).should().save(unreadAlert);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when alert does not exist")
        void shouldThrowWhenNotFound() {
            given(alertRepository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> alertService.markAsRead(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
            then(alertRepository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("markAllAsRead()")
    class MarkAllAsRead {
        @Test
        @DisplayName("should mark all unread alerts as read")
        void shouldMarkAllAsRead() {
            given(alertRepository.findByIsReadFalseOrderByCreatedAtDesc()).willReturn(List.of(unreadAlert));

            alertService.markAllAsRead();

            assertThat(unreadAlert.isRead()).isTrue();
            then(alertRepository).should().saveAll(List.of(unreadAlert));
        }
    }

    @Nested
    @DisplayName("createAlert()")
    class CreateAlert {
        @Test
        @DisplayName("should create and save a new alert")
        void shouldCreateAlert() {
            given(alertRepository.save(any(Alert.class))).willAnswer(inv -> inv.getArgument(0));

            Alert result = alertService.createAlert(
                    Alert.AlertType.HIGH_DEMAND,
                    "High demand detected",
                    testProduct,
                    Alert.Severity.INFO
            );

            assertThat(result).isNotNull();
            assertThat(result.getType()).isEqualTo(Alert.AlertType.HIGH_DEMAND);
            assertThat(result.getMessage()).isEqualTo("High demand detected");
            assertThat(result.getProduct()).isEqualTo(testProduct);
            assertThat(result.getSeverity()).isEqualTo(Alert.Severity.INFO);
            assertThat(result.isRead()).isFalse();
            then(alertRepository).should().save(any(Alert.class));
        }
    }
}
