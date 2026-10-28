
CREATE TABLE merchant_budget_mappings (
                                          id BIGSERIAL PRIMARY KEY,
                                          user_id BIGINT NOT NULL,
                                          store_name VARCHAR(255) NOT NULL,
                                          sub_budget_id BIGINT NOT NULL,

                                          CONSTRAINT uk_merchant_budget_user_store
                                              UNIQUE (user_id, store_name)
);

CREATE INDEX idx_merchant_budget_mappings_user_id
    ON merchant_budget_mappings(user_id);
