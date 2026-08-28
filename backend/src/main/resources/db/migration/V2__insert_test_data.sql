INSERT INTO users (email)
VALUES
    ('sean@example.com'),
    ('test@example.com'),
    ('demo@example.com');

INSERT INTO receipts (store_name, receipt_date, total_amount, user_id)
VALUES
    ('REMA 1000', '2026-08-01', 245.50,
     (SELECT id FROM users WHERE email = 'sean@example.com')),

    ('KIWI', '2026-08-03', 189.90,
     (SELECT id FROM users WHERE email = 'sean@example.com')),

    ('Meny', '2026-08-05', 523.40,
     (SELECT id FROM users WHERE email = 'sean@example.com')),

    ('Coop Mega', '2026-08-08', 312.75,
     (SELECT id FROM users WHERE email = 'test@example.com'));