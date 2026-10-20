-- Optimistic-locking version of a scan, sent with each scan event so consumers can ignore
-- duplicate and out-of-date events without comparing clocks across instances.
ALTER TABLE receipt_scans
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

-- An outbox event Kafka keeps rejecting (e.g. too large) is set aside after a few attempts
-- instead of holding back every event behind it.
ALTER TABLE outbox_events
    ADD COLUMN attempts INT NOT NULL DEFAULT 0,
    ADD COLUMN last_error VARCHAR(1000),
    ADD COLUMN failed_at TIMESTAMP WITHOUT TIME ZONE;

DROP INDEX idx_outbox_events_unpublished;

CREATE INDEX idx_outbox_events_pending
    ON outbox_events(id)
    WHERE published_at IS NULL AND failed_at IS NULL;
