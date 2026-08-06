package com.stockflowai.modules.analytics.service;

import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.modules.analytics.dto.PredictionResponse;
import com.stockflowai.modules.analytics.dto.SalesAnalyticsResponse;
import com.stockflowai.modules.analytics.entity.AiPrediction;
import com.stockflowai.modules.analytics.repository.AiPredictionRepository;
import com.stockflowai.modules.billing.entity.InvoiceItem;
import com.stockflowai.modules.billing.entity.Sale;
import com.stockflowai.modules.billing.repository.InvoiceItemRepository;
import com.stockflowai.modules.billing.repository.SaleRepository;
import com.stockflowai.modules.inventory.repository.InventoryRepository;
import com.stockflowai.modules.product.entity.Product;
import com.stockflowai.modules.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
@DisplayName("AnalyticsService Unit Tests")
class AnalyticsServiceTest {

    @Mock private SaleRepository saleRepository;
    @Mock private InvoiceItemRepository invoiceItemRepository;
    @Mock private ProductRepository productRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private AiPredictionRepository aiPredictionRepository;

    private RestTemplate mockRestTemplate;

    @InjectMocks
    private AnalyticsService analyticsService;

    private Product testProduct;

    @BeforeEach
    void setUp() {
        testProduct = Product.builder()
                .id("prod-1")
                .name("Keyboard")
                .sku("ELEC-KEY01")
                .build();

        mockRestTemplate = mock(RestTemplate.class);
        // Inject mock RestTemplate using ReflectionTestUtils since it's instantiated inside the service
        ReflectionTestUtils.setField(analyticsService, "restTemplate", mockRestTemplate);
        ReflectionTestUtils.setField(analyticsService, "aiServiceUrl", "http://localhost:8000");
    }

    @Nested
    @DisplayName("getSalesAnalytics()")
    class GetSalesAnalytics {
        @Test
        @DisplayName("should compute all revenue metrics, sales charts, and top products correctly")
        void shouldComputeMetrics() {
            LocalDateTime now = LocalDateTime.of(2026, 6, 6, 10, 0);

            Sale sale1 = Sale.builder()
                    .invoiceNumber("INV-001")
                    .totalAmount(100.0)
                    .gstAmount(18.0)
                    .discount(10.0)
                    .createdAt(now)
                    .build();

            Sale sale2 = Sale.builder()
                    .invoiceNumber("INV-002")
                    .totalAmount(250.0)
                    .gstAmount(45.0)
                    .discount(20.0)
                    .createdAt(now)
                    .build();

            InvoiceItem item1 = InvoiceItem.builder()
                    .product(testProduct)
                    .quantity(5)
                    .totalAmount(100.0)
                    .build();

            given(saleRepository.findAll()).willReturn(List.of(sale1, sale2));
            given(invoiceItemRepository.findAll()).willReturn(List.of(item1));

            SalesAnalyticsResponse response = analyticsService.getSalesAnalytics();

            assertThat(response).isNotNull();
            assertThat(response.getTotalRevenue()).isEqualTo(350.0);
            assertThat(response.getTotalTax()).isEqualTo(63.0);
            assertThat(response.getTotalDiscount()).isEqualTo(30.0);
            assertThat(response.getTotalOrders()).isEqualTo(2);

            // Verify salesChart has one day aggregated
            assertThat(response.getSalesChart()).hasSize(1);
            assertThat(response.getSalesChart().get(0).getDate()).isEqualTo("2026-06-06");
            assertThat(response.getSalesChart().get(0).getRevenue()).isEqualTo(350.0);
            assertThat(response.getSalesChart().get(0).getCount()).isEqualTo(2);

            // Verify top selling products
            assertThat(response.getTopSellingProducts()).hasSize(1);
            assertThat(response.getTopSellingProducts().get(0).getProductName()).isEqualTo("Keyboard");
            assertThat(response.getTopSellingProducts().get(0).getUnitsSold()).isEqualTo(5L);
            assertThat(response.getTopSellingProducts().get(0).getSalesRevenue()).isEqualTo(100.0);
        }
    }

    @Nested
    @DisplayName("getProductPrediction()")
    class GetProductPrediction {

        @Test
        @DisplayName("should throw ResourceNotFoundException when product does not exist")
        void shouldThrowWhenNotFound() {
            given(productRepository.findById("nonexistent")).willReturn(Optional.empty());

            assertThatThrownBy(() -> analyticsService.getProductPrediction("nonexistent"))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("should fetch prediction from AI microservice and persist when online")
        void shouldFetchPredictionOnline() {
            given(productRepository.findById("prod-1")).willReturn(Optional.of(testProduct));
            given(inventoryRepository.getTotalStockByProduct("prod-1")).willReturn(10);

            PredictionResponse mockResponse = PredictionResponse.builder()
                    .productId("prod-1")
                    .productName("Keyboard")
                    .sku("ELEC-KEY01")
                    .currentStock(10.0)
                    .predictedDemand(45.0)
                    .confidenceScore(0.89)
                    .recommendation("Restock immediately")
                    .forecastTimeline(new ArrayList<>())
                    .build();

            given(mockRestTemplate.getForObject(eq("http://localhost:8000/api/predict/prod-1"), eq(PredictionResponse.class)))
                    .willReturn(mockResponse);

            PredictionResponse response = analyticsService.getProductPrediction("prod-1");

            assertThat(response).isNotNull();
            assertThat(response.getPredictedDemand()).isEqualTo(45.0);
            assertThat(response.getConfidenceScore()).isEqualTo(0.89);

            // Verify prediction is saved to repository
            then(aiPredictionRepository).should().save(argThat(prediction ->
                prediction.getProduct().equals(testProduct) &&
                prediction.getPredictedDemand().equals(45.0) &&
                prediction.getConfidenceScore().equals(0.89) &&
                prediction.getForecastPeriod().equals("Next 30 Days")
            ));
        }

        @Test
        @DisplayName("should fallback to moving average heuristic prediction when AI service is offline")
        void shouldFallbackWhenOffline() {
            given(productRepository.findById("prod-1")).willReturn(Optional.of(testProduct));
            given(inventoryRepository.getTotalStockByProduct("prod-1")).willReturn(15);

            InvoiceItem historyItem = InvoiceItem.builder()
                    .product(testProduct)
                    .quantity(10)
                    .build();
            given(invoiceItemRepository.findAll()).willReturn(List.of(historyItem));

            // Force RestTemplate to throw error to simulate AI service offline
            given(mockRestTemplate.getForObject(anyString(), any()))
                    .willThrow(new RuntimeException("Connection Refused"));

            PredictionResponse response = analyticsService.getProductPrediction("prod-1");

            assertThat(response).isNotNull();
            // Fallback demand = 10 * 1.2 = 12.0
            assertThat(response.getPredictedDemand()).isEqualTo(12.0);
            assertThat(response.getConfidenceScore()).isEqualTo(0.50);
            // Current stock (15) > demand (12) -> Stock levels optimal
            assertThat(response.getRecommendation()).isEqualTo("Stock levels are optimal.");

            // Verify prediction timeline has 4 points
            assertThat(response.getForecastTimeline()).hasSize(4);

            // Verify prediction is saved to repository
            then(aiPredictionRepository).should().save(argThat(prediction ->
                    prediction.getProduct().equals(testProduct) &&
                    prediction.getPredictedDemand().equals(12.0) &&
                    prediction.getConfidenceScore().equals(0.50)
            ));
        }
    }
}
