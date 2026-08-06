# StockFlow AI — System Architecture

StockFlow AI is designed as a modular monolith on the backend with a React Single Page Application (SPA) on the frontend, and a dedicated Python FastAPI service for AI-driven demand forecasting.

## Architecture Diagram

```mermaid
graph TB
    subgraph "Frontend - React + Vite + TypeScript"
        UI["React Dashboard & POS SPA<br/>Tailwind CSS + Framer Motion"]
        Redux["Redux Toolkit<br/>State Management"]
        Charts["Recharts<br/>Analytics Visualization"]
        WS_Client["STOMP WebSocket Client"]
    end

    subgraph "API Gateway / Proxy"
        NGINX["Nginx Web Server"]
    end

    subgraph "Backend - Spring Boot 3 & Java 21"
        Auth["Auth Module<br/>JWT + Spring Security"]
        Inventory["Inventory Module<br/>Stock & Warehouse Mgmt"]
        Billing["Billing & POS Module<br/>GST Invoice & PDF Generation"]
        Analytics["Analytics & Reporting Module"]
        Alerts["Alerts Module<br/>WebSocket Broadcast"]
        Barcode["Barcode / QR Module<br/>ZXing Code Generator"]
    end

    subgraph "AI Microservice - Python"
        ML["Demand Forecasting Engine<br/>Prophet & Scikit-Learn"]
        API_AI["FastAPI REST Server"]
    end

    subgraph "Infrastructure"
        PG["PostgreSQL Database<br/>(16 Tables, composite indexes)"]
        Redis["Redis Cache<br/>(Optional session/metrics caching)"]
        RMQ["RabbitMQ Broker<br/>(Event-driven queues)"]
        Mail["SMTP Server<br/>(MailHog / Email notifications)"]
    end

    UI --> NGINX
    NGINX --> Auth
    Auth --> Inventory
    Auth --> Billing
    Auth --> Analytics
    Auth --> Alerts
    Auth --> Barcode
    
    Inventory --> PG
    Billing --> PG
    Analytics --> Redis
    Alerts --> RMQ
    
    Analytics --> API_AI
    API_AI --> ML
    API_AI --> PG
    
    UI -->|WebSocket STOMP| Alerts
```

## Module Responsibilities

### 1. Spring Boot Backend Monolith
*   **Auth Module**: Provides token-based authentication (JWT) with Role-Based Access Control (RBAC). Roles include `ADMIN`, `MANAGER`, `STAFF`, and `CASHIER`.
*   **Inventory Module**: Manages products, categories, stock adjustments, batch tracking, and warehouses. Integrates with the Alerts module to check for low stock thresholds.
*   **Billing & POS Module**: Processes cashier checkouts, calculates GST amounts, tracks sales history, generates professional PDF receipts via OpenPDF, and fires billing events.
*   **Barcode/QR Module**: Generates barcodes (CODE_128) and QR codes for products using the ZXing library, enabling instant POS scans.
*   **Analytics Module**: Groups sales and invoice data to generate metrics, and coordinates REST requests to the AI Forecasting microservice.
*   **Alerts Module**: Handles system warnings (low stock, expiring items) and broadcasts them in real time over STOMP WebSocket channels (`/topic/alerts`).

### 2. Python FastAPI AI Microservice
*   **Demand Forecaster**: Computes time-series sales forecasting using historical sales data from the PostgreSQL database.
*   **Reorder Engine**: Suggests optimal reorder levels and quantities based on lead times and expected demand.
*   **Fallback Heuristic**: The Spring Boot backend maintains a fallback moving average prediction calculation in case the AI service is offline.

### 3. Messaging & Events (RabbitMQ)
*   `stock.updates`: Published by `InventoryService` whenever stock levels adjust. Consumed to trigger real-time UI sync.
*   `stock.alerts`: Published by `InventoryService` when quantity falls below the minimum stock level. Consumed by the Alerts module to broadcast STOMP alerts.
*   `billing.events`: Published by `BillingService` after successful checkout. Consumed by the Analytics and Inventory modules to adjust stocks and recalculate metrics.
*   `ai.triggers`: Scheduled cron events to prompt the AI microservice to retrain models or recalculate predictions.
