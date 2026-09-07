-- Create parent receipts table
CREATE TABLE receipts (
                          id BIGSERIAL PRIMARY KEY,
                          user_id BIGINT NOT NULL,
                          store_name VARCHAR(255) NOT NULL,
                          receipt_date DATE NOT NULL,
                          total_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
                          created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create child receipt items table
CREATE TABLE receipt_items (
                               id BIGSERIAL PRIMARY KEY,
                               receipt_id BIGINT NOT NULL,
                               name VARCHAR(255) NOT NULL,
                               quantity DECIMAL(10, 2) NOT NULL DEFAULT 1.00,
                               price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
                               category VARCHAR(100),
                               CONSTRAINT fk_receipt FOREIGN KEY (receipt_id)
                                   REFERENCES receipts (id)
                                   ON DELETE CASCADE
);

-- Indexing foreign keys for rapid search operations (Great talking point for exams!)
CREATE INDEX idx_receipts_user_id ON receipts(user_id);
CREATE INDEX idx_receipt_items_receipt_id ON receipt_items(receipt_id);
