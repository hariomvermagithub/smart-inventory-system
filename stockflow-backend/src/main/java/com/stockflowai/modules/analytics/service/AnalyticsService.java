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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {

    private final SaleRepository saleRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final AiPredictionRepository aiPredictionRepository;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${ai-service.url:http://localhost:8000}")
    private String aiServiceUrl;

    @Transactional(readOnly = true)
    public SalesAnalyticsResponse getSalesAnalytics() {
        List<Sale> sales = saleRepository.findAll();
        List<InvoiceItem> items = invoiceItemRepository.findAll();

        double totalRevenue = sales.stream().mapToDouble(Sale::getTotalAmount).sum();
        double totalTax = sales.stream().mapToDouble(Sale::getGstAmount).sum();
        double totalDiscount = sales.stream().mapToDouble(Sale::getDiscount).sum();
        long totalOrders = sales.size();

        // Calculate Daily Metric
        Map<String, SalesAnalyticsResponse.DailyMetric> dailyMetrics = new HashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (Sale sale : sales) {
            String dateStr = sale.getCreatedAt().format(formatter);
            SalesAnalyticsResponse.DailyMetric metric = dailyMetrics.computeIfAbsent(dateStr, d -> new SalesAnalyticsResponse.DailyMetric(d, 0.0, 0L));
            metric.setRevenue(metric.getRevenue() + sale.getTotalAmount());
            metric.setCount(metric.getCount() + 1);
        }
        List<SalesAnalyticsResponse.DailyMetric> salesChart = new ArrayList<>(dailyMetrics.values());
        salesChart.sort(Comparator.comparing(SalesAnalyticsResponse.DailyMetric::getDate));

        // Top Selling Products
        Map<Product, Long> productUnits = new HashMap<>();
        Map<Product, Double> productRev = new HashMap<>();
        for (InvoiceItem item : items) {
            productUnits.put(item.getProduct(), productUnits.getOrDefault(item.getProduct(), 0L) + item.getQuantity());
            productRev.put(item.getProduct(), productRev.getOrDefault(item.getProduct(), 0.0) + item.getTotalAmount());
        }

        List<SalesAnalyticsResponse.ProductPopularity> topSelling = productUnits.entrySet().stream()
                .map(entry -> new SalesAnalyticsResponse.ProductPopularity(
                        entry.getKey().getName(),
                        entry.getKey().getSku(),
                        entry.getValue(),
                        productRev.get(entry.getKey())
                ))
                .sorted(Comparator.comparing(SalesAnalyticsResponse.ProductPopularity::getUnitsSold).reversed())
                .limit(5)
                .collect(Collectors.toList());

        return SalesAnalyticsResponse.builder()
                .totalRevenue(totalRevenue)
                .totalTax(totalTax)
                .totalDiscount(totalDiscount)
                .totalOrders(totalOrders)
                .salesChart(salesChart)
                .topSellingProducts(topSelling)
                .build();
    }

    @Transactional
    public PredictionResponse getProductPrediction(String productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        Integer stock = inventoryRepository.getTotalStockByProduct(productId);
        double currentStock = stock != null ? stock.doubleValue() : 0.0;

        try {
            // Call AI microservice endpoint
            String url = String.format("%s/api/predict/%s", aiServiceUrl, productId);
            log.info("Requesting forecasting from AI Microservice: {}", url);
            PredictionResponse response = restTemplate.getForObject(url, PredictionResponse.class);
            if (response != null) {
                // Save prediction to database
                AiPrediction aiPrediction = AiPrediction.builder()
                        .product(product)
                        .predictedDemand(response.getPredictedDemand())
                        .confidenceScore(response.getConfidenceScore())
                        .forecastPeriod("Next 30 Days")
                        .build();
                aiPredictionRepository.save(aiPrediction);
                return response;
            }
        } catch (Exception e) {
            log.error("AI forecasting service is unavailable, calculating fallback moving average", e);
        }

        // Fallback: simple forecasting heuristic
        double fallbackDemand = calculateHeuristicDemand(productId);
        double confidence = 0.50; // low confidence for fallback
        String recommendation = fallbackDemand > currentStock ? 
                String.format("Restock Suggested: Order %d units.", (int) (fallbackDemand - currentStock)) : 
                "Stock levels are optimal.";

        // Forecast timeline fallback (next 4 weeks)
        List<PredictionResponse.ForecastPoint> timeline = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 1; i <= 4; i++) {
            timeline.add(new PredictionResponse.ForecastPoint(
                    today.plusWeeks(i).toString(),
                    fallbackDemand / 4.0
            ));
        }

        PredictionResponse response = PredictionResponse.builder()
                .productId(productId)
                .productName(product.getName())
                .sku(product.getSku())
                .currentStock(currentStock)
                .predictedDemand(fallbackDemand)
                .confidenceScore(confidence)
                .recommendation(recommendation)
                .forecastTimeline(timeline)
                .build();

        // Save prediction to DB
        AiPrediction aiPrediction = AiPrediction.builder()
                .product(product)
                .predictedDemand(fallbackDemand)
                .confidenceScore(confidence)
                .forecastPeriod("Next 30 Days")
                .build();
        aiPredictionRepository.save(aiPrediction);

        return response;
    }

    private double calculateHeuristicDemand(String productId) {
        // Average sales for the product
        List<InvoiceItem> items = invoiceItemRepository.findAll();
        double totalSold = items.stream()
                .filter(item -> item.getProduct().getId().equals(productId))
                .mapToDouble(InvoiceItem::getQuantity)
                .sum();
        
        return totalSold > 0 ? totalSold * 1.2 : 25.0; // default restock volume
    }
}
