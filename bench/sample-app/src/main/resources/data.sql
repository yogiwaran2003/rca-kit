INSERT INTO customer (name, email, phone) VALUES ('Asha Rao', 'asha.rao@example.com', '+91 90000 00001');
INSERT INTO customer (name, email, phone) VALUES ('Lee Chen', 'lee.chen@example.com', '+1 555 0100');

INSERT INTO product (name, price, stock, version) VALUES ('Keyboard', 2499.00, 50, 0);
INSERT INTO product (name, price, stock, version) VALUES ('Mouse', 999.00, 100, 0);
INSERT INTO product (name, price, stock, version) VALUES ('Monitor', 12999.00, 10, 0);

INSERT INTO orders (customer_id, status, created_at) VALUES (1, 'PAID', '2026-12-01 18:30:00+00:00');
INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES (1, 1, 1, 2499.00);
INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES (1, 2, 2, 999.00);
INSERT INTO payment (order_id, amount, status, created_at) VALUES (1, 4497.00, 'CAPTURED', '2026-12-01 18:30:05+00:00');