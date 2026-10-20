-- Scanned receipt drafts now live in receipt-service (receipt_scans); a notification only
-- points to its scan by scan_id.
DROP TABLE notification_draft_items;

ALTER TABLE notifications
    DROP COLUMN store_name,
    DROP COLUMN location,
    DROP COLUMN receipt_date,
    DROP COLUMN total_amount;

-- One notification per scan, updated as the scan moves through its lifecycle.
-- last_event_at is the occurredAt of the last event applied, so duplicate or stale events
-- are ignored. Resolved notifications (scan submitted, discarded or retried) are hidden but
-- kept, so a redelivered event can't bring them back.
ALTER TABLE notifications
    ADD COLUMN resolved BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN last_event_at TIMESTAMP WITHOUT TIME ZONE;

DROP INDEX idx_notifications_user_created;

CREATE INDEX idx_notifications_user_visible
    ON notifications(user_id, resolved, created_at DESC);
