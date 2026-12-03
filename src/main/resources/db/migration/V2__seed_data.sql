-- V2__seed_data.sql
-- Demo seed data: 1 admin user, 3 warehouses, 5 products

CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO users (name, email, password_hash, role, active)
VALUES (
    'System Admin',
    'admin@wms.local',
    crypt('Admin@123', gen_salt('bf', 10)),
    'ADMIN',
    TRUE
);

INSERT INTO warehouses (code, name, location, capacity, active)
VALUES
    ('WH-NYC', 'New York Fulfillment Center', 'Newark, NJ', 50000, TRUE),
    ('WH-LAX', 'Los Angeles West Hub', 'Ontario, CA', 75000, TRUE),
    ('WH-CHI', 'Chicago Central Depot', 'Naperville, IL', 40000, TRUE);

INSERT INTO products (sku, name, description, category, unit_price, reorder_level, active)
VALUES
    ('SKU-LAP-001', 'ProBook 14 Laptop', '14-inch business laptop, 16GB RAM, 512GB SSD', 'Electronics', 1099.99, 10, TRUE),
    ('SKU-MON-002', 'UltraView 27 Monitor', '27-inch 4K IPS USB-C monitor', 'Electronics', 379.50, 15, TRUE),
    ('SKU-KEY-003', 'MechType Wireless Keyboard', 'Low-profile mechanical wireless keyboard', 'Peripherals', 119.00, 25, TRUE),
    ('SKU-MOU-004', 'Precision Ergonomic Mouse', 'Wireless ergonomic optical mouse', 'Peripherals', 59.99, 30, TRUE),
    ('SKU-RTR-005', 'NetCore WiFi 6E Router', 'Tri-band enterprise mesh router', 'Networking', 249.00, 12, TRUE);
