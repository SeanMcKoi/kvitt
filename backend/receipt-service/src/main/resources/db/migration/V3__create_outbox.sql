-- Transactional outbox: events are written here in the same transaction as the change they
-- describe, and OutboxRelay publishes them to Kafka afterwards. Either both the change and
-- the event happen, or neither does.
CREATE TABLE outbox_events (
                               id BIGSERIAL PRIMARY KEY,
                               topic VARCHAR(255) NOT NULL,
                               message_key VARCHAR(255),
                               event_type VARCHAR(100) NOT NULL,
                               payload TEXT NOT NULL,
                               created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
                               published_at TIMESTAMP WITHOUT TIME ZONE
);

-- The relay only ever looks for unpublished rows, oldest first
CREATE INDEX idx_outbox_events_unpublished
    ON outbox_events(id)
    WHERE published_at IS NULL;
