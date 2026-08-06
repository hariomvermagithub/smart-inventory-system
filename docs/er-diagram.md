# StockFlow AI — Entity-Relationship (ER) Diagram

The StockFlow AI system uses a relational database schema designed for high-integrity transactional processing and low-latency analytics query support. The schema includes composite indexes and audit trail triggers.

## ER Diagram

```mermaid
erDiagram
    USERS {
        UUID id PK
        VARCHAR username UK
        VARCHAR email UK
        VARCHAR password
        VARCHAR role
        BOOLEAN active
        TIMESTAMP created_at
    }

    ROLES {
        BIGINT id PK
        VARCHAR name UK
        TEXT permissions
    }

    CATEGORIES {
        BIGINT id PK
        VARCHAR name UK
        VARCHAR description
        VARCHAR icon
        BIGINT parent_category_id FK
    }

    SUPPLIERS {
        BIGINT id PK
        VARCHAR company_name UK
        VARCHAR contact_person
        VARCHAR email
        VARCHAR phone
        TEXT address
        DECIMAL rating
        TIMESTAMP created_at
    }

    PRODUCTS {
        UUID id PK
        VARCHAR name
        VARCHAR sku UK
        VARCHAR barcode UK
        VARCHAR qr_code
        DECIMAL purchase_price
        DECIMAL selling_price
        DECIMAL gst_percentage
        VARCHAR image_url
        BIGINT category_id FK
        BIGINT supplier_id FK
        DATE expiry_date
        TIMESTAMP created_at
    }

    WAREHOUSES {
        BIGINT id PK
        VARCHAR name UK
        VARCHAR location
        DOUBLE capacity
        UUID manager_id FK
    }

    INVENTORY {
        BIGINT id PK
        UUID product_id FK
        BIGINT warehouse_id FK
        INTEGER quantity
        INTEGER min_stock_level
        VARCHAR batch_number
        TIMESTAMP last_restocked
        TIMESTAMP updated_at
    }

    SALES {
        BIGINT id PK
        VARCHAR invoice_number UK
        DECIMAL total_amount
        DECIMAL gst_amount
        DECIMAL discount
        VARCHAR payment_method
        VARCHAR cashier_username
        TIMESTAMP created_at
    }

    INVOICES {
        BIGINT id PK
        BIGINT sale_id FK
        VARCHAR gst_number
        VARCHAR pdf_url
        BOOLEAN email_sent
        TIMESTAMP created_at
    }

    INVOICE_ITEMS {
        BIGINT id PK
        BIGINT sale_id FK
        UUID product_id FK
        INTEGER quantity
        DECIMAL unit_price
        DECIMAL gst_amount
        DECIMAL total_amount
    }

    PAYMENTS {
        BIGINT id PK
        BIGINT sale_id FK
        VARCHAR method
        DECIMAL amount
        VARCHAR transaction_id UK
        VARCHAR status
        TIMESTAMP created_at
    }

    STOCK_HISTORY {
        BIGINT id PK
        UUID product_id FK
        INTEGER previous_qty
        INTEGER new_qty
        VARCHAR change_type
        VARCHAR changed_by
        VARCHAR notes
        TIMESTAMP timestamp
    }

    ALERTS {
        BIGINT id PK
        VARCHAR type
        VARCHAR message
        UUID product_id FK
        VARCHAR severity
        BOOLEAN is_read
        TIMESTAMP created_at
    }

    PURCHASE_ORDERS {
        BIGINT id PK
        BIGINT supplier_id FK
        VARCHAR status
        DECIMAL total_cost
        TIMESTAMP expected_delivery
        TIMESTAMP created_at
    }

    PURCHASE_ORDER_ITEMS {
        BIGINT id PK
        BIGINT purchase_order_id FK
        UUID product_id FK
        INTEGER quantity
        DECIMAL unit_cost
    }

    AUDIT_LOGS {
        BIGINT id PK
        VARCHAR username
        VARCHAR action
        VARCHAR resource
        TEXT details
        VARCHAR ip_address
        TIMESTAMP timestamp
    }

    USERS }o--|| ROLES : has
    PRODUCTS }o--|| CATEGORIES : categorized_by
    PRODUCTS }o--|| SUPPLIERS : supplied_by
    CATEGORIES }o--|| CATEGORIES : parent_child
    INVENTORY }o--|| PRODUCTS : holds
    INVENTORY }o--|| WAREHOUSES : located_in
    INVOICE_ITEMS }o--|| SALES : belongs_to
    INVOICE_ITEMS }o--|| PRODUCTS : references
    INVOICES ||--|| SALES : bills
    PAYMENTS ||--|| SALES : clears
    STOCK_HISTORY }o--|| PRODUCTS : records
    ALERTS }o--|| PRODUCTS : concerns
    PURCHASE_ORDERS }o--|| SUPPLIERS : issues_to
    PURCHASE_ORDER_ITEMS }o--|| PURCHASE_ORDERS : contains
    PURCHASE_ORDER_ITEMS }o--|| PRODUCTS : includes
    WAREHOUSES }o--|| USERS : managed_by
```

## Schema Optimization Details
1. **Indexes**: Composite indexes are placed on `inventory(product_id, warehouse_id)` for quick inventory queries, and `invoice_items(sale_id, product_id)` to speed up invoice renderings.
2. **Audit Trails**: Changes to the inventory trigger inserts into `stock_history`, maintaining a detailed audit log of who changed what stock levels and why.
3. **Soft/Hard Constraints**: Cascades are restricted on core catalog tables (like `categories` and `products`) to prevent accidental orphaned inventory records.
