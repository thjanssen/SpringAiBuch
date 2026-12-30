INSERT INTO customer_order (id, customer_name, order_date, delivery_date, order_status) VALUES (1001, 'Thorben', CURRENT_DATE - 8 DAY, CURRENT_DATE - 5 DAY, 3);
INSERT INTO customer_order (id, customer_name, order_date, delivery_date, order_status) VALUES (1002, 'Sandra', CURRENT_DATE - 33 DAY, CURRENT_DATE - 30 DAY, 3);
INSERT INTO customer_order (id, customer_name, order_date, delivery_date, order_status) VALUES (1003, 'Thorben', CURRENT_DATE - 1 DAY, NULL, 1);
INSERT INTO order_position (id, order_id, product, quantity) VALUES (1001, 1001, 'Bleistift', 1);
INSERT INTO order_position (id, order_id, product, quantity) VALUES (1002, 1002, 'Papier', 2);
INSERT INTO order_position (id, order_id, product, quantity) VALUES (1003, 1003, 'Kugelschreiber', 1);
