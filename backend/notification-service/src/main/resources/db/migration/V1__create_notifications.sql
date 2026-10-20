CREATE TABLE notifications (
                               id BIGSERIAL PRIMARY KEY,
                               user_id BIGINT NOT NULL,
                               type VARCHAR(50) NOT NULL,
                               title VARCHAR(255) NOT NULL,
                               message VARCHAR(1000),
                               scan_id VARCHAR(64) UNIQUE,
                               is_read BOOLEAN NOT NULL DEFAULT FALSE,
                               created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- The receipt parsed by a completed scan, waiting for the user to verify it
                               store_name VARCHAR(255),
                               location VARCHAR(150),
                               receipt_date DATE,
                               total_amount NUMERIC(10, 2)
);

CREATE TABLE notification_draft_items (
                                          notification_id BIGINT NOT NULL,
                                          position INT NOT NULL,
                                          name VARCHAR(255),
                                          quantity NUMERIC(10, 2),
                                          price NUMERIC(10, 2),
                                          category VARCHAR(100),
                                          PRIMARY KEY (notification_id, position),
                                          CONSTRAINT fk_notification FOREIGN KEY (notification_id)
                                              REFERENCES notifications (id)
                                              ON DELETE CASCADE
);

CREATE INDEX idx_notifications_user_created
    ON notifications(user_id, created_at DESC);
