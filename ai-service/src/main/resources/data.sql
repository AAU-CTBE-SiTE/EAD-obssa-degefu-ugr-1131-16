-- Dedicated analytical/knowledge dataset for AI Q&A.
-- This is intentionally separate from customer_db / order_db / product_db.

DELETE FROM order_items;
DELETE FROM ai_orders;
DELETE FROM products;
DELETE FROM customers;

INSERT INTO customers (id, first_name, last_name, email) VALUES
    (101, 'Alice', 'Johnson', 'alice.johnson@example.com'),
    (102, 'Bob', 'Smith', 'bob.smith@example.com');

INSERT INTO products (id, name, description, price, stock_quantity, category) VALUES
    (1, 'Samsung 29', '29-inch Samsung display', 399.99, 50, 'Electronics'),
    (2, 'iPhone 16', 'Apple smartphone', 999.00, 30, 'Electronics'),
    (3, 'Dell Laptop', 'Dell business laptop', 1299.00, 20, 'Computers');

-- Customer 101 places 3 orders
INSERT INTO ai_orders (id, customer_id, order_date) VALUES
    (1001, 101, '2026-01-10 10:00:00'),
    (1002, 101, '2026-01-15 11:30:00'),
    (1003, 101, '2026-02-01 09:15:00');

-- Customer 102 places 2 orders
INSERT INTO ai_orders (id, customer_id, order_date) VALUES
    (1004, 102, '2026-01-20 14:00:00'),
    (1005, 102, '2026-02-05 16:45:00');

INSERT INTO order_items (id, order_id, product_id, quantity, unit_price) VALUES
    (1, 1001, 1, 2, 399.99),
    (2, 1002, 2, 1, 999.00),
    (3, 1003, 1, 1, 399.99),
    (4, 1004, 1, 1, 399.99),
    (5, 1005, 3, 1, 1299.00);
