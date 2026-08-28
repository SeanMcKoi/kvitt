CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,
                       email VARCHAR(255) NOT NULL UNIQUE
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