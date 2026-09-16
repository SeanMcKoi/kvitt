CREATE TABLE fixed_expenses (
                                id BIGSERIAL PRIMARY KEY,
                                user_id BIGINT NOT NULL,
                                amount NUMERIC(10, 2) NOT NULL,
                                category VARCHAR(50) NOT NULL
);

CREATE INDEX idx_fixed_expenses_user_id
    ON fixed_expenses(user_id);