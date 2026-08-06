-- V4__create_sales_invoices.sql

CREATE TABLE sales (
    id VARCHAR(36) PRIMARY KEY,
    invoice_number VARCHAR(100) NOT NULL UNIQUE,
    total_amount DOUBLE PRECISION NOT NULL,
    gst_amount DOUBLE PRECISION NOT NULL,
    discount DOUBLE PRECISION DEFAULT 0.0,
    payment_method VARCHAR(50) NOT NULL,
    cashier_id VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE invoice_items (
    id SERIAL PRIMARY KEY,
    sale_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    quantity INT NOT NULL,
    unit_price DOUBLE PRECISION NOT NULL,
    gst_percentage DOUBLE PRECISION NOT NULL,
    gst_amount DOUBLE PRECISION NOT NULL,
    total_amount DOUBLE PRECISION NOT NULL,
    CONSTRAINT fk_invoice_items_sale FOREIGN KEY(sale_id) REFERENCES sales(id) ON DELETE CASCADE,
    CONSTRAINT fk_invoice_items_product FOREIGN KEY(product_id) REFERENCES products(id) ON DELETE RESTRICT
);

CREATE TABLE invoices (
    id SERIAL PRIMARY KEY,
    sale_id VARCHAR(36) NOT NULL UNIQUE,
    pdf_path VARCHAR(255),
    email_sent BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_invoices_sale FOREIGN KEY(sale_id) REFERENCES sales(id) ON DELETE CASCADE
);

CREATE TABLE payments (
    id SERIAL PRIMARY KEY,
    sale_id VARCHAR(36) NOT NULL UNIQUE,
    status VARCHAR(50) NOT NULL,
    amount DOUBLE PRECISION NOT NULL,
    transaction_id VARCHAR(100),
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_sale FOREIGN KEY(sale_id) REFERENCES sales(id) ON DELETE CASCADE
);

CREATE INDEX idx_sales_invoice_number ON sales(invoice_number);
CREATE INDEX idx_invoice_items_sale ON invoice_items(sale_id);
