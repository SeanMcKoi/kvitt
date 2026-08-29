CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,
                       email VARCHAR(255) NOT NULL UNIQUE,
                       password VARCHAR(255) NOT NULL
);

CREATE TABLE receipts (
                          id BIGSERIAL PRIMARY KEY,
                          store_name VARCHAR(255),
                          receipt_date DATE,
                          total_amount NUMERIC(12, 2),
                          user_id BIGINT NOT NULL,

                          CONSTRAINT fk_receipt_user
                              FOREIGN KEY (user_id)
                                  REFERENCES users(id)
);

CREATE TABLE receipt_items (
                               id BIGSERIAL PRIMARY KEY,
                               name VARCHAR(255) NOT NULL,
                               quantity NUMERIC(10, 2) NOT NULL,
                               price NUMERIC(12, 2) NOT NULL,
                               receipt_id BIGINT NOT NULL,

                               CONSTRAINT fk_receipt_item_receipt
                                   FOREIGN KEY (receipt_id)
                                       REFERENCES receipts(id)
                                       ON DELETE CASCADE
);