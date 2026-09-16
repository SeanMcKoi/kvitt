CREATE TABLE budgets (
                         id BIGSERIAL PRIMARY KEY,
                         user_id BIGINT NOT NULL UNIQUE,
                         amount NUMERIC(10, 2) NOT NULL
);

CREATE TABLE receipt_spending (
                                  receipt_id BIGINT PRIMARY KEY,
                                  user_id BIGINT NOT NULL,
                                  receipt_date DATE,
                                  total_amount NUMERIC(10, 2)
);

CREATE INDEX idx_receipt_spending_user_id
    ON receipt_spending(user_id);

CREATE INDEX idx_receipt_spending_date
    ON receipt_spending(receipt_date);