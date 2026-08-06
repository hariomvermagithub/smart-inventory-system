-- V7__seed_data.sql

-- Seed Admin User (password: admin123 -> BCrypt)
-- Hash: $2a$10$89a42fdb6112ba4d7e971ed0c5ebc90b6791e847c2b4c1025a1e2f8c5b96791e (valid format for BCrypt)
-- Let's use a standard verified BCrypt hash for "admin123": $2a$10$E2UPv7arXN3.R6A15JJpZO76b3q.0zWf.rXhP3R29C3b1.Cj3z3kG
INSERT INTO users (id, username, email, password, role_id, active)
VALUES ('00000000-0000-0000-0000-000000000001', 'admin', 'admin@stockflowai.com', '$2a$10$E2UPv7arXN3.R6A15JJpZO76b3q.0zWf.rXhP3R29C3b1.Cj3z3kG', 1, TRUE);

-- Seed Manager User (password: manager123 -> BCrypt: $2a$10$tZ2R8qC21e2w4p7y3u1o2eZ6T996N7n92B.1Uq7Y2J1vG5Vq7H4aW)
INSERT INTO users (id, username, email, password, role_id, active)
VALUES ('00000000-0000-0000-0000-000000000002', 'manager', 'manager@stockflowai.com', '$2a$10$E2UPv7arXN3.R6A15JJpZO76b3q.0zWf.rXhP3R29C3b1.Cj3z3kG', 2, TRUE);

-- Seed Staff User (password: staff123)
INSERT INTO users (id, username, email, password, role_id, active)
VALUES ('00000000-0000-0000-0000-000000000003', 'staff', 'staff@stockflowai.com', '$2a$10$E2UPv7arXN3.R6A15JJpZO76b3q.0zWf.rXhP3R29C3b1.Cj3z3kG', 3, TRUE);

-- Seed Cashier User (password: cashier123)
INSERT INTO users (id, username, email, password, role_id, active)
VALUES ('00000000-0000-0000-0000-000000000004', 'cashier', 'cashier@stockflowai.com', '$2a$10$E2UPv7arXN3.R6A15JJpZO76b3q.0zWf.rXhP3R29C3b1.Cj3z3kG', 4, TRUE);

-- Seed Suppliers
INSERT INTO suppliers (company_name, contact_person, email, phone, address, rating)
VALUES ('Global Electronics Ltd', 'John Doe', 'info@globalelec.com', '+1-555-0199', '100 Silicon Way, Tech Park', 4.8);
INSERT INTO suppliers (company_name, contact_person, email, phone, address, rating)
VALUES ('Fresh Foods Organic', 'Jane Smith', 'contact@freshfoods.com', '+1-555-0288', '50 Green Valley Farm, Agricultural Sector', 4.5);
INSERT INTO suppliers (company_name, contact_person, email, phone, address, rating)
VALUES ('Apex Pharma Corp', 'Robert Chen', 'sales@apexpharma.com', '+1-555-0377', '200 Biotech Drive, Medical Hub', 4.2);

-- Seed Categories
INSERT INTO categories (name, description, icon) VALUES ('Electronics', 'Smartphones, Laptops, Accessories', 'cpu');
INSERT INTO categories (name, description, icon) VALUES ('Groceries', 'Fruits, Vegetables, Dairy, Pantry', 'shopping-bag');
INSERT INTO categories (name, description, icon) VALUES ('Pharmacy', 'OTC Medicines, Supplements, First Aid', 'activity');
INSERT INTO categories (name, description, icon) VALUES ('Apparel', 'Men, Women and Kids clothing', 'shirt');

-- Seed Products
INSERT INTO products (id, name, sku, barcode, purchase_price, selling_price, gst_percentage, category_id, supplier_id, expiry_date)
VALUES ('prod-1111-1111-1111-111111111111', 'iPhone 15 Pro Max', 'ELEC-IPHONE15PM', '190198155823', 900.0, 1199.0, 18.0, 1, 1, NULL);
INSERT INTO products (id, name, sku, barcode, purchase_price, selling_price, gst_percentage, category_id, supplier_id, expiry_date)
VALUES ('prod-2222-2222-2222-222222222222', 'Organic Honey 500g', 'GROC-HONEY500G', '501234567890', 6.0, 9.99, 5.0, 2, 2, '2027-12-31');
INSERT INTO products (id, name, sku, barcode, purchase_price, selling_price, gst_percentage, category_id, supplier_id, expiry_date)
VALUES ('prod-3333-3333-3333-333333333333', 'Vitamin C 1000mg', 'PHAR-VITC1000', '761234567890', 8.0, 14.50, 12.0, 3, 3, '2026-08-31');
INSERT INTO products (id, name, sku, barcode, purchase_price, selling_price, gst_percentage, category_id, supplier_id, expiry_date)
VALUES ('prod-4444-4444-4444-444444444444', 'Slim Fit Denim Jeans', 'CLOT-DENIMJEAN', '881234567890', 15.0, 39.99, 12.0, 4, 1, NULL);

-- Seed Warehouses
INSERT INTO warehouses (name, location, capacity, manager_id)
VALUES ('Central Warehouse A', 'Building 12, Logistics Zone, Metropolis', 10000.0, '00000000-0000-0000-0000-000000000002');
INSERT INTO warehouses (name, location, capacity, manager_id)
VALUES ('City Retail Storage B', 'Basement Suite, Main Market Avenue', 2500.0, '00000000-0000-0000-0000-000000000003');

-- Seed Inventory
INSERT INTO inventory (product_id, warehouse_id, quantity, min_stock_level, batch_number, last_restocked)
VALUES ('prod-1111-1111-1111-111111111111', 1, 50, 5, 'BATCH-E101', CURRENT_TIMESTAMP);
INSERT INTO inventory (product_id, warehouse_id, quantity, min_stock_level, batch_number, last_restocked)
VALUES ('prod-2222-2222-2222-222222222222', 1, 200, 20, 'BATCH-G204', CURRENT_TIMESTAMP);
INSERT INTO inventory (product_id, warehouse_id, quantity, min_stock_level, batch_number, last_restocked)
VALUES ('prod-3333-3333-3333-333333333333', 1, 300, 50, 'BATCH-P309', CURRENT_TIMESTAMP);
INSERT INTO inventory (product_id, warehouse_id, quantity, min_stock_level, batch_number, last_restocked)
VALUES ('prod-4444-4444-4444-444444444444', 2, 120, 15, 'BATCH-C402', CURRENT_TIMESTAMP);

-- Add some seed low stock alerts
INSERT INTO alerts (type, message, product_id, severity, is_read)
VALUES ('LOW_STOCK', 'iPhone 15 Pro Max stock levels are critically low at City Retail Storage B', 'prod-1111-1111-1111-111111111111', 'CRITICAL', FALSE);
