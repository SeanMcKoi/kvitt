DO $$
DECLARE
    demo_user CONSTANT BIGINT := 1;
    months    CONSTANT INT    := 48;
    first_month DATE := (date_trunc('month', current_date) - make_interval(months => months - 1))::date;
    month_start DATE;
    receipts_this_month INT;
    receipt_day DATE;
    receipt_time TIMESTAMP;
    store RECORD;
    new_receipt_id BIGINT;
    item_count INT;
    years_ago NUMERIC;
    price_factor NUMERIC;
    receipt_total NUMERIC;
BEGIN
    PERFORM setseed(0.1830);

    CREATE TEMP TABLE demo_catalog (
        kind     TEXT    NOT NULL,
        name     TEXT    NOT NULL,
        price    NUMERIC NOT NULL,
        category TEXT    NOT NULL,
        freq     NUMERIC NOT NULL,
        weighed  BOOLEAN NOT NULL DEFAULT FALSE,
        pant     NUMERIC
    ) ON COMMIT DROP;

    INSERT INTO demo_catalog (kind, name, price, category, freq, weighed, pant) VALUES
        ('grocery', 'TINE LETTMELK 1L',          22.90, 'DAIRY_AND_EGGS',       10, FALSE, NULL),
        ('grocery', 'HELMELK 1L',                23.90, 'DAIRY_AND_EGGS',        3, FALSE, NULL),
        ('grocery', 'EGG 12STK FRITTGÅENDE',     54.90, 'DAIRY_AND_EGGS',        5, FALSE, NULL),
        ('grocery', 'NORVEGIA 1KG',             129.90, 'DAIRY_AND_EGGS',        3, FALSE, NULL),
        ('grocery', 'JARLSBERG 450G',            79.90, 'DAIRY_AND_EGGS',        2, FALSE, NULL),
        ('grocery', 'SMØR 250G',                 39.90, 'DAIRY_AND_EGGS',        3, FALSE, NULL),
        ('grocery', 'RØMME LETT 300G',           21.90, 'DAIRY_AND_EGGS',        2, FALSE, NULL),
        ('grocery', 'YOGHURT VANILJE 4X125G',    26.90, 'DAIRY_AND_EGGS',        3, FALSE, NULL),
        ('grocery', 'GRØNN TINE SKYR 500G',      34.90, 'DAIRY_AND_EGGS',        2, FALSE, NULL),
        ('grocery', 'GROVBRØD HJEMMEBAKT 750G',  39.90, 'BAKERY',                8, FALSE, NULL),
        ('grocery', 'SURDEIGSBRØD',              52.00, 'BAKERY',                2, FALSE, NULL),
        ('grocery', 'KNEKKEBRØD GROVT 520G',     32.40, 'BAKERY',                3, FALSE, NULL),
        ('grocery', 'SKOLEBRØD',                 18.90, 'BAKERY',                2, FALSE, NULL),
        ('grocery', 'TORTILLA 8STK ORIGINAL',    24.90, 'BAKERY',                3, FALSE, NULL),
        ('grocery', 'BANANER',                   27.90, 'FRUIT_AND_VEGETABLES',  7, TRUE,  NULL),
        ('grocery', 'EPLER RØDE',                39.90, 'FRUIT_AND_VEGETABLES',  4, TRUE,  NULL),
        ('grocery', 'POTET ALMUE',               24.90, 'FRUIT_AND_VEGETABLES',  4, TRUE,  NULL),
        ('grocery', 'GULROT 1KG BEGER',          19.90, 'FRUIT_AND_VEGETABLES',  4, FALSE, NULL),
        ('grocery', 'LØK GUL 1KG',               17.90, 'FRUIT_AND_VEGETABLES',  3, FALSE, NULL),
        ('grocery', 'AVOKADO 2PK',               29.90, 'FRUIT_AND_VEGETABLES',  3, FALSE, NULL),
        ('grocery', 'AGURK',                     19.90, 'FRUIT_AND_VEGETABLES',  4, FALSE, NULL),
        ('grocery', 'TOMATER BEGER 400G',        34.90, 'FRUIT_AND_VEGETABLES',  3, FALSE, NULL),
        ('grocery', 'SITRON',                     7.90, 'FRUIT_AND_VEGETABLES',  2, FALSE, NULL),
        ('grocery', 'ISBERGSALAT',               24.90, 'FRUIT_AND_VEGETABLES',  2, FALSE, NULL),
        ('grocery', 'KYLLINGFILET 1KG',         119.00, 'MEAT_AND_POULTRY',      4, FALSE, NULL),
        ('grocery', 'KJØTTDEIG 400G',            49.90, 'MEAT_AND_POULTRY',      5, FALSE, NULL),
        ('grocery', 'PÅLEGGSKINKE 200G',         34.90, 'MEAT_AND_POULTRY',      3, FALSE, NULL),
        ('grocery', 'GRILLPØLSER 600G',          54.90, 'MEAT_AND_POULTRY',      2, FALSE, NULL),
        ('grocery', 'BACON 150G',                32.90, 'MEAT_AND_POULTRY',      2, FALSE, NULL),
        ('grocery', 'LAKSEFILET FERSK',         249.00, 'FISH_AND_SEAFOOD',      2, TRUE,  NULL),
        ('grocery', 'TORSKEFILET 400G',          89.90, 'FISH_AND_SEAFOOD',      1, FALSE, NULL),
        ('grocery', 'MAKRELL I TOMAT 170G',      24.90, 'FISH_AND_SEAFOOD',      2, FALSE, NULL),
        ('grocery', 'PASTA PENNE 1KG',           22.90, 'PANTRY',                4, FALSE, NULL),
        ('grocery', 'RIS JASMIN 1KG',            34.90, 'PANTRY',                2, FALSE, NULL),
        ('grocery', 'TOMATSAUS BASILIKUM 500G',  18.90, 'PANTRY',                3, FALSE, NULL),
        ('grocery', 'KNUSTE TOMATER 400G',       11.90, 'PANTRY',                3, FALSE, NULL),
        ('grocery', 'TACOKRYDDER 28G',            9.90, 'PANTRY',                3, FALSE, NULL),
        ('grocery', 'KAFFE FILTERMALT 500G',     69.90, 'PANTRY',                3, FALSE, NULL),
        ('grocery', 'HAVREGRYN 1KG',             29.90, 'PANTRY',                2, FALSE, NULL),
        ('grocery', 'KETCHUP 1KG',               39.90, 'PANTRY',                1, FALSE, NULL),
        ('grocery', 'FISKEBOLLER I BUESJONG',    29.90, 'PANTRY',                1, FALSE, NULL),
        ('grocery', 'GRANDIOSA ORIGINAL',        54.90, 'FROZEN_FOOD',           3, FALSE, NULL),
        ('grocery', 'FROSNE ERTER 500G',         27.90, 'FROZEN_FOOD',           1, FALSE, NULL),
        ('grocery', 'ISKREM VANILJE 2L',         69.90, 'FROZEN_FOOD',           1, FALSE, NULL),
        ('grocery', 'FREIA MELKESJOKOLADE 200G', 44.90, 'SNACKS_AND_SWEETS',     3, FALSE, NULL),
        ('grocery', 'KVIKK LUNSJ 6PK',           49.90, 'SNACKS_AND_SWEETS',     2, FALSE, NULL),
        ('grocery', 'POTETGULL SALT 250G',       39.90, 'SNACKS_AND_SWEETS',     2, FALSE, NULL),
        ('grocery', 'SMÅGODT LØSVEKT',          149.00, 'SNACKS_AND_SWEETS',     1, TRUE,  NULL),
        ('grocery', 'COCA-COLA ZERO 1,5L',       32.90, 'BEVERAGES',             4, FALSE, 3.00),
        ('grocery', 'PEPSI MAX 0,5L',            22.90, 'BEVERAGES',             3, FALSE, 2.00),
        ('grocery', 'FARRIS NATURELL 1,5L',      24.90, 'BEVERAGES',             2, FALSE, 3.00),
        ('grocery', 'APPELSINJUICE 1L',          32.90, 'BEVERAGES',             3, FALSE, NULL),
        ('grocery', 'RINGNES PILSNER 0,5L',      39.90, 'ALCOHOL',               1, FALSE, 2.00),
        ('grocery', 'TOALETTPAPIR 8PK',          64.90, 'HOUSEHOLD',             2, FALSE, NULL),
        ('grocery', 'OPPVASKMIDDEL 500ML',       27.90, 'HOUSEHOLD',             1, FALSE, NULL),
        ('grocery', 'VASKEPULVER COLOR 1KG',     89.90, 'HOUSEHOLD',             1, FALSE, NULL),
        ('grocery', 'SERVIETTER 50STK',          29.90, 'HOUSEHOLD',             1, FALSE, NULL),
        ('grocery', 'TANNKREM 75ML',             24.90, 'PERSONAL_CARE',         1, FALSE, NULL),
        ('grocery', 'SJAMPO 250ML',              49.90, 'PERSONAL_CARE',         1, FALSE, NULL),
        ('grocery', 'KATTEMAT 12X85G',           79.90, 'PETS',                  1, FALSE, NULL),

        ('kiosk',   'KAFFE STOR',                49.00, 'BEVERAGES',             5, FALSE, NULL),
        ('kiosk',   'PØLSE I BRØD',              39.00, 'MEAT_AND_POULTRY',      3, FALSE, NULL),
        ('kiosk',   'BOLLE',                     29.00, 'BAKERY',                3, FALSE, NULL),
        ('kiosk',   'COCA-COLA 0,5L',            34.90, 'BEVERAGES',             3, FALSE, 2.00),
        ('kiosk',   'SMASH 100G',                29.90, 'SNACKS_AND_SWEETS',     2, FALSE, NULL),

        ('wine',    'RØDVIN ITALIA 0,75L',      179.90, 'ALCOHOL',               4, FALSE, NULL),
        ('wine',    'HVITVIN TYSKLAND 0,75L',   159.90, 'ALCOHOL',               3, FALSE, NULL),
        ('wine',    'MUSSERENDE CAVA 0,75L',    149.90, 'ALCOHOL',               2, FALSE, NULL),
        ('wine',    'IPA 0,33L',                 59.90, 'ALCOHOL',               3, FALSE, 2.00);

    CREATE TEMP TABLE demo_stores (
        name      TEXT NOT NULL,
        location  TEXT NOT NULL,
        kind      TEXT NOT NULL,
        weight    INT  NOT NULL,
        min_items INT  NOT NULL,
        max_items INT  NOT NULL
    ) ON COMMIT DROP;

    INSERT INTO demo_stores VALUES
        ('KIWI',         'Solli, Oslo',          'grocery', 5, 4, 12),
        ('REMA 1000',    'Grünerløkka, Oslo',    'grocery', 5, 4, 12),
        ('Coop Extra',   'Lillestrøm',           'grocery', 3, 5, 14),
        ('MENY',         'Majorstuen, Oslo',     'grocery', 2, 4, 10),
        ('Coop Obs',     'Lillestrøm',           'grocery', 1, 8, 18),
        ('Bunnpris',     'Grünerløkka, Oslo',    'grocery', 1, 2, 6),
        ('Spar',         'Torshov, Oslo',        'grocery', 1, 2, 6),
        ('Narvesen',     'Oslo S',               'kiosk',   2, 1, 3),
        ('Vinmonopolet', 'Oslo City',            'wine',    1, 1, 3);

    FOR m IN 0 .. months - 1 LOOP
        month_start := (first_month + make_interval(months => m))::date;

        receipts_this_month := 3 + floor(random() * 4)::int
                + CASE WHEN extract(month FROM month_start) = 12 THEN 2 ELSE 0 END;

        years_ago := (current_date - month_start) / 365.0;

        FOR r IN 1 .. receipts_this_month LOOP
            receipt_day := month_start
                    + floor(random() * extract(day FROM (month_start + interval '1 month' - interval '1 day')))::int;

            CONTINUE WHEN receipt_day > current_date;

            receipt_time := receipt_day + make_interval(hours => 8 + floor(random() * 14)::int,
                                                        mins => floor(random() * 60)::int);

            SELECT s.* INTO store
            FROM demo_stores s, generate_series(1, s.weight)
            ORDER BY random()
            LIMIT 1;

            item_count := store.min_items + floor(random() * (store.max_items - store.min_items + 1))::int;
            price_factor := power(1.045, -years_ago) * (0.97 + random() * 0.06);

            INSERT INTO receipts (user_id, store_name, location, receipt_date, total_amount, created_at, is_verified)
            VALUES (demo_user, store.name, store.location, receipt_day, 0, receipt_time, TRUE)
            RETURNING id INTO new_receipt_id;

            INSERT INTO receipt_items (receipt_id, name, quantity, price, category)
            SELECT new_receipt_id,
                   c.name,
                   CASE
                       WHEN c.weighed THEN round((0.25 + random() * 1.25)::numeric, 2)
                       WHEN random() < 0.15 THEN 2
                       ELSE 1
                   END,
                   CASE
                       WHEN c.price < 15 THEN round(c.price * price_factor, 1)
                       ELSE greatest(round(c.price * price_factor) - 0.10, 0)
                   END,
                   c.category
            FROM (
                SELECT *
                FROM demo_catalog
                WHERE kind = store.kind
                ORDER BY -ln(1 - random()) / freq
                LIMIT item_count
            ) c;

            INSERT INTO receipt_items (receipt_id, name, quantity, price, category)
            SELECT new_receipt_id, 'PANT', i.quantity, c.pant, 'DEPOSIT'
            FROM receipt_items i
            JOIN demo_catalog c ON c.name = i.name AND c.kind = store.kind
            WHERE i.receipt_id = new_receipt_id
              AND c.pant IS NOT NULL;

            SELECT round(sum(i.price * i.quantity), 2) INTO receipt_total
            FROM receipt_items i
            WHERE i.receipt_id = new_receipt_id;

            UPDATE receipts SET total_amount = receipt_total WHERE id = new_receipt_id;

            INSERT INTO outbox_events (topic, message_key, event_type, payload, created_at)
            SELECT 'receipt-events',
                   new_receipt_id::text,
                   'ReceiptCreated',
                   json_build_object(
                           'eventId', gen_random_uuid()::text,
                           'eventType', 'ReceiptCreated',
                           'occurredAt', to_char(receipt_time, 'YYYY-MM-DD"T"HH24:MI:SS'),
                           'receiptId', new_receipt_id,
                           'userId', demo_user,
                           'storeName', store.name,
                           'receiptDate', to_char(receipt_day, 'YYYY-MM-DD'),
                           'totalAmount', receipt_total,
                           'items', json_agg(json_build_object(
                                   'name', i.name,
                                   'quantity', i.quantity,
                                   'price', i.price,
                                   'category', i.category
                           ) ORDER BY i.id)
                   )::text,
                   now()
            FROM receipt_items i
            WHERE i.receipt_id = new_receipt_id;
        END LOOP;
    END LOOP;
END
$$;
