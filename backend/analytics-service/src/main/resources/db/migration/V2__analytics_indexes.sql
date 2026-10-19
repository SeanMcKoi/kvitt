CREATE INDEX idx_receipt_snapshots_user_id_receipt_date ON receipt_snapshots(user_id, receipt_date);

CREATE INDEX idx_receipt_snapshot_items_lower_name ON receipt_snapshot_items(lower(name));
