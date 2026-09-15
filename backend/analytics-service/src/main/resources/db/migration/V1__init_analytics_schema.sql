CREATE TABLE receipt_snapshots (
                          id BIGINT PRIMARY KEY,
                          user_id BIGINT NOT NULL,
                          store_name VARCHAR(255),
                          receipt_date DATE,
                          total_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
                          last_event_id VARCHAR(255),
                          last_event_occurred_at TIMESTAMP WITHOUT TIME ZONE,
                          updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE receipt_snapshot_items (
                               id BIGSERIAL PRIMARY KEY,
                               receipt_id BIGINT NOT NULL,
                               name VARCHAR(255) NOT NULL,
                               quantity DECIMAL(10, 2) NOT NULL DEFAULT 1.00,
                               price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
                               category VARCHAR(100),
                               CONSTRAINT fk_receipt_snapshot FOREIGN KEY (receipt_id)
                                   REFERENCES receipt_snapshots (id)
                                   ON DELETE CASCADE
);

CREATE INDEX idx_receipt_snapshots_user_id ON receipt_snapshots(user_id);
CREATE INDEX idx_receipt_snapshot_items_receipt_id ON receipt_snapshot_items(receipt_id);
CREATE INDEX idx_receipt_snapshot_items_category ON receipt_snapshot_items(category);
