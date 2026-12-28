CREATE TEMPORARY TABLE notification_fields_preflight (
    incomplete_notifications BIGINT NOT NULL,
    CONSTRAINT notification_fields_must_be_present CHECK (incomplete_notifications = 0)
);

INSERT INTO notification_fields_preflight (incomplete_notifications)
SELECT COUNT(*) FROM notifications WHERE title IS NULL OR content IS NULL OR level IS NULL;

DROP TEMPORARY TABLE notification_fields_preflight;

SET @realtime_original_sql_mode = @@SESSION.sql_mode;
SET SESSION sql_mode = CONCAT_WS(',', NULLIF(@realtime_original_sql_mode, ''), 'STRICT_ALL_TABLES');

ALTER TABLE notifications
    MODIFY title VARCHAR(255) NOT NULL,
    MODIFY content VARCHAR(255) NOT NULL,
    MODIFY level ENUM('INFO', 'WARNING', 'ERROR') NOT NULL;

SET SESSION sql_mode = @realtime_original_sql_mode;
