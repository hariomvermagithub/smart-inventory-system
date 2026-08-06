package com.stockflowai.common.messaging;

import com.stockflowai.common.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RabbitEventConsumer {

    private final SimpMessagingTemplate messagingTemplate;

    @RabbitListener(queues = RabbitConfig.BILLING_EVENTS_QUEUE)
    public void consumeBillingEvent(String saleId) {
        log.info("Consumed billing event for Sale ID: {}", saleId);
        // Send payload to WebSocket clients subscribed to /topic/billing
        messagingTemplate.convertAndSend("/topic/billing", saleId);
    }

    @RabbitListener(queues = RabbitConfig.STOCK_UPDATES_QUEUE)
    public void consumeStockUpdate(String inventoryId) {
        log.info("Consumed stock update for Inventory ID: {}", inventoryId);
        // Send payload to WebSocket clients subscribed to /topic/stock
        messagingTemplate.convertAndSend("/topic/stock", inventoryId);
    }

    @RabbitListener(queues = RabbitConfig.STOCK_ALERTS_QUEUE)
    public void consumeStockAlert(String alertId) {
        log.info("Consumed stock alert for Alert ID: {}", alertId);
        // Send payload to WebSocket clients subscribed to /topic/alerts
        messagingTemplate.convertAndSend("/topic/alerts", alertId);
    }
}
