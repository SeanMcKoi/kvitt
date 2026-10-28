
CREATE TABLE sub_budgets (
                             id BIGSERIAL PRIMARY KEY,
                             user_id BIGINT NOT NULL,
                             name VARCHAR(100) NOT NULL,
                             amount NUMERIC(10, 2) NOT NULL
);

CREATE INDEX idx_sub_budgets_user_id
    ON sub_budgets(user_id);
