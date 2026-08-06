package com.stockflowai.common.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String BILLING_EVENTS_QUEUE = "billing.events";
    public static final String STOCK_UPDATES_QUEUE = "stock.updates";
    public static final String STOCK_ALERTS_QUEUE = "stock.alerts";

    @Bean
    public Queue billingEventsQueue() {
        return new Queue(BILLING_EVENTS_QUEUE, true);
    }

    @Bean
    public Queue stockUpdatesQueue() {
        return new Queue(STOCK_UPDATES_QUEUE, true);
    }

    @Bean
    public Queue stockAlertsQueue() {
        return new Queue(STOCK_ALERTS_QUEUE, true);
    }
}
