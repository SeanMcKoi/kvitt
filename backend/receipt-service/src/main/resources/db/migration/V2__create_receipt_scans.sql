-- A receipt image uploaded for background scanning, and the draft parsed from it.
-- The draft only becomes a row in receipts when the user verifies and submits it.
CREATE TABLE receipt_scans (
                               id VARCHAR(36) PRIMARY KEY,
                               user_id BIGINT NOT NULL,
                               status VARCHAR(30) NOT NULL,
                               file_name VARCHAR(255),
                               content_type VARCHAR(100),
                               attempts INT NOT NULL DEFAULT 0,
                               error_message VARCHAR(1000),

    -- Parsed draft (READY_FOR_REVIEW and later)
                               store_name VARCHAR(255),
                               location VARCHAR(150),
                               receipt_date DATE,
                               total_amount DECIMAL(10, 2),

    -- The receipt created when the draft was submitted
                               receipt_id BIGINT,

                               created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
                               updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
                               processing_started_at TIMESTAMP WITHOUT TIME ZONE
);

CREATE TABLE receipt_scan_items (
                                    scan_id VARCHAR(36) NOT NULL,
                                    position INT NOT NULL,
                                    name VARCHAR(255),
                                    quantity DECIMAL(10, 2),
                                    price DECIMAL(10, 2),
                                    category VARCHAR(100),
                                    PRIMARY KEY (scan_id, position),
                                    CONSTRAINT fk_scan_items_scan FOREIGN KEY (scan_id)
                                        REFERENCES receipt_scans (id)
                                        ON DELETE CASCADE
);

-- Kept apart from receipt_scans so listing scans never loads image bytes.
-- Deleted once the scan is submitted or discarded.
CREATE TABLE receipt_scan_images (
                                     scan_id VARCHAR(36) PRIMARY KEY,
                                     data BYTEA NOT NULL,
                                     CONSTRAINT fk_scan_images_scan FOREIGN KEY (scan_id)
                                         REFERENCES receipt_scans (id)
                                         ON DELETE CASCADE
);

CREATE INDEX idx_receipt_scans_user_status ON receipt_scans(user_id, status);
CREATE INDEX idx_receipt_scans_status_updated ON receipt_scans(status, updated_at);
