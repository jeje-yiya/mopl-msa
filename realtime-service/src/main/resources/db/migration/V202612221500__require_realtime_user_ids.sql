CREATE TEMPORARY TABLE realtime_user_ids_preflight (
    missing_ids BIGINT NOT NULL,
    CONSTRAINT realtime_user_ids_must_be_present CHECK (missing_ids = 0)
);

INSERT INTO realtime_user_ids_preflight (missing_ids)
SELECT (SELECT COUNT(*) FROM follows WHERE follower_id IS NULL OR followee_id IS NULL)
     + (SELECT COUNT(*) FROM notifications WHERE receiver_id IS NULL);

DROP TEMPORARY TABLE realtime_user_ids_preflight;

SET @realtime_original_sql_mode = @@SESSION.sql_mode;
SET SESSION sql_mode = CONCAT_WS(',', NULLIF(@realtime_original_sql_mode, ''), 'STRICT_ALL_TABLES');

ALTER TABLE follows
    MODIFY follower_id BINARY(16) NOT NULL,
    MODIFY followee_id BINARY(16) NOT NULL;

ALTER TABLE notifications
    MODIFY receiver_id BINARY(16) NOT NULL;

SET SESSION sql_mode = @realtime_original_sql_mode;
