CREATE TABLE budget_history (
                                id BIGSERIAL PRIMARY KEY,
                                user_id BIGINT NOT NULL,
                                year INTEGER NOT NULL,
                                month INTEGER NOT NULL,
                                budget_amount NUMERIC(10,2) NOT NULL,
                                spent NUMERIC(10,2) NOT NULL,
                                fixed_expenses NUMERIC(10,2) NOT NULL,
                                total_used NUMERIC(10,2) NOT NULL,
                                remaining NUMERIC(10,2) NOT NULL,
                                CONSTRAINT uq_budget_history_user_month UNIQUE (user_id, year, month)
);

CREATE INDEX idx_budget_history_user_id
    ON budget_history(user_id);