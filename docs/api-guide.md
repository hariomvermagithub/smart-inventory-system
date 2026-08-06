# StockFlow AI — API Guide

The StockFlow AI backend provides a secure, RESTful JSON API. All endpoints (except public auth ones) require a valid JSON Web Token (JWT) in the `Authorization` header.

## Authentication & Authorization
*   **Header Format**: `Authorization: Bearer <JWT_TOKEN>`
*   **Roles Supported**: `ADMIN`, `MANAGER`, `STAFF`, `CASHIER`

---

## Authentication Endpoints

### 1. User Registration
*   **Endpoint**: `/api/auth/register`
*   **Method**: `POST`
*   **Access**: Public
*   **Request Body**:
```json
{
  "username": "cashier_john",
  "email": "john@stockflowai.com",
  "password": "Password123!",
  "roleName": "CASHIER"
}
```

### 2. User Login
*   **Endpoint**: `/api/auth/login`
*   **Method**: `POST`
*   **Access**: Public
*   **Request Body**:
```json
{
  "username": "cashier_john",
  "password": "Password123!"
}
```
*   **Response Body**:
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "7c8e9b62-fa23-456f-87a1...",
  "username": "cashier_john",
  "role": "CASHIER"
}
```

---

## Product Management Endpoints

### 1. List Products (Paginated & Searchable)
*   **Endpoint**: `/api/products`
*   **Method**: `GET`
*   **Access**: Authenticated (`STAFF` or higher)
*   **Query Parameters**:
    *   `query` (optional): Search SKU, Name, or Barcode (e.g. `?query=keyboard`)
    *   `page` (optional): 0-indexed page number (default: `0`)
    *   `size` (optional): Page size (default: `10`)
*   **Response Body**:
```json
{
  "content": [
    {
      "id": "a1b2c3d4-e5f6-7a8b-9c0d-e1f2a3b4c5d6",
      "name": "Mechanical Keyboard",
      "sku": "ELEC-KB-01",
      "barcode": "8901234567890",
      "purchasePrice": 45.00,
      "sellingPrice": 79.99,
      "gstPercentage": 18.0,
      "categoryName": "Electronics",
      "supplierName": "LogiTech Dist",
      "totalStock": 150
    }
  ],
  "pageNumber": 0,
  "pageSize": 10,
  "totalElements": 1,
  "totalPages": 1,
  "last": true
}
```

---

## Inventory Endpoints

### 1. Adjust Stock Level
*   **Endpoint**: `/api/inventory/adjust`
*   **Method**: `POST`
*   **Access**: `MANAGER` or higher
*   **Request Body**:
```json
{
  "productId": "a1b2c3d4-e5f6-7a8b-9c0d-e1f2a3b4c5d6",
  "warehouseId": 1,
  "quantity": 25,
  "batchNumber": "BATCH-2026-A",
  "reason": "RESTOCK"
}
```

### 2. View Low Stock Alerts
*   **Endpoint**: `/api/inventory/low-stock`
*   **Method**: `GET`
*   **Access**: Authenticated (`STAFF` or higher)

---

## POS & Billing Endpoints

### 1. Checkout (Process Sale)
*   **Endpoint**: `/api/billing/create`
*   **Method**: `POST`
*   **Access**: `CASHIER` or higher
*   **Request Body**:
```json
{
  "items": [
    {
      "productId": "a1b2c3d4-e5f6-7a8b-9c0d-e1f2a3b4c5d6",
      "warehouseId": 1,
      "quantity": 2
    }
  ],
  "discount": 5.0,
  "paymentMethod": "CASH"
}
```
*   **Response Body**:
```json
{
  "saleId": 402,
  "invoiceNumber": "INV-2026-000402",
  "totalAmount": 154.98,
  "gstAmount": 28.80,
  "discount": 5.00,
  "pdfUrl": "/invoices/INV-2026-000402.pdf",
  "createdAt": "2026-06-06T10:15:30Z"
}
```

### 2. Scan & Retrieve Product
*   **Endpoint**: `/api/billing/scan/{barcode}`
*   **Method**: `GET`
*   **Access**: `CASHIER` or higher

---

## AI Prediction Endpoints

### 1. Get Demand Forecasting
*   **Endpoint**: `/api/ai/predict-stock/{productId}`
*   **Method**: `GET`
*   **Access**: `MANAGER` or higher
*   **Response Body**:
```json
{
  "productId": "a1b2c3d4-e5f6-7a8b-9c0d-e1f2a3b4c5d6",
  "productName": "Mechanical Keyboard",
  "sku": "ELEC-KB-01",
  "currentStock": 10.0,
  "predictedDemand": 45.0,
  "confidenceScore": 0.88,
  "recommendation": "Restock Suggested: Order 35 units.",
  "forecastTimeline": [
    { "date": "2026-06-13", "predictedVolume": 11.25 },
    { "date": "2026-06-20", "predictedVolume": 11.25 },
    { "date": "2026-06-27", "predictedVolume": 11.25 },
    { "date": "2026-07-04", "predictedVolume": 11.25 }
  ]
}
```
