INSERT INTO users (email, password)
VALUES
    ('sean@example.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
    ('test@example.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
    ('demo@example.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy');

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