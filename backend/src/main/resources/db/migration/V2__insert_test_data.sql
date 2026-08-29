-- =========================================================
-- Demo user
-- Email: demo@user.com
-- Password: password123
-- =========================================================

DELETE FROM users WHERE email = 'demo@user.com';

-- Insert the demo user with the correct cryptographic structure
INSERT INTO users (email, password)
VALUES (
           'demo@user.com',
           '$2a$10$ExmaSbUGb7emTfw/PVcjIOmd645VrJkkqFpmaNU4cRzqhCFnkZyhW'
       );


-- Demo receipts

INSERT INTO receipts (store_name, receipt_date, total_amount, user_id)
VALUES
    (
        'REMA 1000',
        '2026-08-01',
        245.50,
        (SELECT id FROM users WHERE email = 'demo@user.com')
    ),
    (
        'KIWI',
        '2026-08-03',
        189.90,
        (SELECT id FROM users WHERE email = 'demo@user.com')
    ),
    (
        'Meny',
        '2026-08-05',
        523.40,
        (SELECT id FROM users WHERE email = 'demo@user.com')
    ),
    (
        'Coop Mega',
        '2026-08-08',
        312.75,
        (SELECT id FROM users WHERE email = 'demo@user.com')
    ),
    (
        'REMA 1000',
        '2026-08-12',
        367.40,
        (SELECT id FROM users WHERE email = 'demo@user.com')
    ),
    (
        'KIWI',
        '2026-08-15',
        278.80,
        (SELECT id FROM users WHERE email = 'demo@user.com')
    ),
    (
        'Meny',
        '2026-08-19',
        641.25,
        (SELECT id FROM users WHERE email = 'demo@user.com')
    ),
    (
        'Coop Mega',
        '2026-08-23',
        421.60,
        (SELECT id FROM users WHERE email = 'demo@user.com')
    );



-- Receipt items

INSERT INTO receipt_items (name, quantity, price, receipt_id)
VALUES
    ('Milk 1L', 2, 21.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-01')),

    ('Bread', 1, 32.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-01')),

    ('Eggs 18-pack', 1, 49.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-01')),

    ('Bananas', 1, 24.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-01')),

    ('Chicken breast', 1, 79.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-01')),

    ('Butter', 1, 36.00,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-01'));



INSERT INTO receipt_items (name, quantity, price, receipt_id)
VALUES
    ('Oat milk', 1, 24.90,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-03')),

    ('Greek yogurt', 2, 29.90,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-03')),

    ('Apples', 1, 34.90,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-03')),

    ('Pasta', 2, 18.90,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-03')),

    ('Tomato sauce', 1, 24.50,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-03')),

    ('Coffee', 1, 28.90,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-03'));




INSERT INTO receipt_items (name, quantity, price, receipt_id)
VALUES
    ('Salmon fillet', 2, 89.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-05')),

    ('Avocado', 2, 19.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-05')),

    ('Cherry tomatoes', 1, 32.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-05')),

    ('Rice 1kg', 1, 34.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-05')),

    ('Olive oil', 1, 79.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-05')),

    ('Protein yogurt', 3, 29.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-05')),

    ('Blueberries', 1, 34.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-05')),

    ('Sparkling water', 2, 13.00,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-05'));



INSERT INTO receipt_items (name, quantity, price, receipt_id)
VALUES
    ('Ground beef', 1, 69.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-08')),

    ('Tortillas', 1, 29.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-08')),

    ('Cheese', 1, 49.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-08')),

    ('Salsa', 1, 24.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-08')),

    ('Lettuce', 1, 19.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-08')),

    ('Potatoes 2kg', 1, 34.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-08')),

    ('Orange juice', 2, 29.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-08')),

    ('Chocolate', 1, 23.55,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-08'));



INSERT INTO receipt_items (name, quantity, price, receipt_id)
VALUES
    ('Chicken breast', 2, 79.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-12')),

    ('Rice', 1, 34.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-12')),

    ('Broccoli', 2, 19.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-12')),

    ('Eggs', 1, 44.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-12')),

    ('Bread', 1, 32.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-12')),

    ('Milk', 2, 21.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-12')),

    ('Cereal', 1, 34.90,
     (SELECT id FROM receipts WHERE store_name = 'REMA 1000'
                                AND receipt_date = '2026-08-12'));



INSERT INTO receipt_items (name, quantity, price, receipt_id)
VALUES
    ('Minced beef', 1, 69.90,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-15')),

    ('Pasta', 2, 18.90,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-15')),

    ('Tomato sauce', 2, 24.50,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-15')),

    ('Parmesan', 1, 39.90,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-15')),

    ('Garlic', 1, 12.90,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-15')),

    ('Onions', 1, 19.90,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-15')),

    ('Energy drink', 2, 24.90,
     (SELECT id FROM receipts WHERE store_name = 'KIWI'
                                AND receipt_date = '2026-08-15'));



INSERT INTO receipt_items (name, quantity, price, receipt_id)
VALUES
    ('Steak', 2, 129.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-19')),

    ('Sweet potatoes', 1, 39.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-19')),

    ('Avocado', 2, 19.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-19')),

    ('Asparagus', 1, 39.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-19')),

    ('Butter', 1, 36.00,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-19')),

    ('Red wine vinegar', 1, 34.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-19')),

    ('Greek yogurt', 2, 29.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-19')),

    ('Berries', 1, 49.90,
     (SELECT id FROM receipts WHERE store_name = 'Meny'
                                AND receipt_date = '2026-08-19'));



INSERT INTO receipt_items (name, quantity, price, receipt_id)
VALUES
    ('Salmon', 1, 109.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-23')),

    ('Eggs', 1, 49.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-23')),

    ('Milk', 2, 21.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-23')),

    ('Bread', 1, 32.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-23')),

    ('Coffee', 1, 79.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-23')),

    ('Bananas', 1, 24.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-23')),

    ('Chicken', 1, 79.90,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-23')),

    ('Yogurt', 1, 22.40,
     (SELECT id FROM receipts WHERE store_name = 'Coop Mega'
                                AND receipt_date = '2026-08-23'));