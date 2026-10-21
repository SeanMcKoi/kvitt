-- One notification per receipt scan, updated as the scan moves through its lifecycle. The scan
-- and its parsed draft live in receipt-service (receipt_scans); a notification only points to
-- its scan by scan_id.
CREATE TABLE notifications (
                               id BIGSERIAL PRIMARY KEY,
                               user_id BIGINT NOT NULL,
                               type VARCHAR(50) NOT NULL,
                               title VARCHAR(255) NOT NULL,
                               message VARCHAR(1000),
                               scan_id VARCHAR(64) UNIQUE,
                               is_read BOOLEAN NOT NULL DEFAULT FALSE,
                               created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Resolved notifications (scan submitted, discarded or retried, or dismissed by the user)
    -- are hidden but kept, so a redelivered event can't bring them back.
                               resolved BOOLEAN NOT NULL DEFAULT FALSE,

    -- Version of the last scan event applied, so duplicate and stale events are ignored.
                               last_scan_version BIGINT
);

CREATE INDEX idx_notifications_user_visible
    ON notifications(user_id, resolved, created_at DESC);
