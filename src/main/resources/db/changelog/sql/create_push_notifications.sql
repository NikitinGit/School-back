CREATE TABLE push_devices (
    id BIGSERIAL PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    expo_token VARCHAR(255) NOT NULL UNIQUE,
    platform VARCHAR(7) NOT NULL CHECK (platform IN ('android', 'ios'))
);
CREATE INDEX idx_push_devices_user ON push_devices(user_id);

CREATE TABLE notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    event_type VARCHAR(40) NOT NULL,
    task_id BIGINT NOT NULL,
    answer_id BIGINT NOT NULL,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (event_type, answer_id)
);
CREATE INDEX idx_notifications_user ON notifications(user_id, id DESC);

-- Одна запись на устройство до получения результата от Expo.
CREATE TABLE push_deliveries (
    id BIGSERIAL PRIMARY KEY,
    notification_id BIGINT NOT NULL REFERENCES notifications(id) ON DELETE CASCADE,
    device_id BIGINT NOT NULL REFERENCES push_devices(id) ON DELETE CASCADE,
    next_attempt_at TIMESTAMPTZ NOT NULL,
    failures INTEGER NOT NULL DEFAULT 0,
    ticket_id TEXT,
    UNIQUE (notification_id, device_id)
);
CREATE INDEX idx_push_deliveries_due ON push_deliveries(next_attempt_at, id);
CREATE INDEX idx_push_deliveries_device ON push_deliveries(device_id);
