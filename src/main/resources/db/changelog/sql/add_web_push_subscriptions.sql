ALTER TABLE push_devices
    ALTER COLUMN expo_token DROP NOT NULL,
    DROP CONSTRAINT push_devices_platform_check,
    ADD COLUMN endpoint VARCHAR(2048) UNIQUE,
    ADD COLUMN p256dh VARCHAR(88),
    ADD COLUMN auth_secret VARCHAR(24),
    ADD CONSTRAINT push_devices_subscription_check CHECK (
        (platform IN ('android', 'ios') AND expo_token IS NOT NULL
            AND endpoint IS NULL AND p256dh IS NULL AND auth_secret IS NULL)
        OR (platform = 'web' AND expo_token IS NULL
            AND endpoint IS NOT NULL AND p256dh IS NOT NULL AND auth_secret IS NOT NULL)
    );
