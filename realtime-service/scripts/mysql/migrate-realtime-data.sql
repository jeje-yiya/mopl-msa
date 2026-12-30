SET SESSION sql_mode = CONCAT_WS(',', NULLIF(@@SESSION.sql_mode, ''), 'STRICT_ALL_TABLES');
START TRANSACTION;

CREATE TEMPORARY TABLE realtime_copy_preflight (
    source_schema VARBINARY(256) NOT NULL,
    conflicting_rows BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT realtime_copy_requires_distinct_schemas CHECK (source_schema <> 'mopl_realtime'),
    CONSTRAINT realtime_copy_requires_no_conflicts CHECK (conflicting_rows = 0)
);

INSERT INTO realtime_copy_preflight (source_schema)
VALUES (IF(@@lower_case_table_names = 0, DATABASE(), LOWER(DATABASE())));

CREATE TEMPORARY TABLE realtime_copy_conflicts AS
SELECT 'follows' AS table_name, legacy.id
FROM follows AS legacy
JOIN mopl_realtime.follows AS destination ON destination.id = legacy.id
WHERE NOT (
    legacy.created_at <=> destination.created_at
    AND legacy.follower_id <=> destination.follower_id
    AND legacy.followee_id <=> destination.followee_id
)
UNION ALL
SELECT 'notifications', legacy.id
FROM notifications AS legacy
JOIN mopl_realtime.notifications AS destination ON destination.id = legacy.id
WHERE NOT (
    legacy.created_at <=> destination.created_at
    AND legacy.receiver_id <=> destination.receiver_id
    AND CAST(CONVERT(legacy.title USING utf8mb4) AS BINARY)
        <=> CAST(CONVERT(destination.title USING utf8mb4) AS BINARY)
    AND CAST(CONVERT(legacy.content USING utf8mb4) AS BINARY)
        <=> CAST(CONVERT(destination.content USING utf8mb4) AS BINARY)
    AND CAST(CONVERT(legacy.level USING utf8mb4) AS BINARY)
        <=> CAST(CONVERT(destination.level USING utf8mb4) AS BINARY)
);

SELECT table_name AS conflicting_table, BIN_TO_UUID(id) AS conflicting_id
FROM realtime_copy_conflicts
ORDER BY table_name, id;

UPDATE realtime_copy_preflight
SET conflicting_rows = (SELECT COUNT(*) FROM realtime_copy_conflicts);

INSERT INTO mopl_realtime.follows (id, created_at, follower_id, followee_id)
SELECT legacy.id, legacy.created_at, legacy.follower_id, legacy.followee_id
FROM (
    SELECT id, created_at, follower_id, followee_id,
           ROW_NUMBER() OVER (
               PARTITION BY follower_id, followee_id
               ORDER BY created_at IS NULL, created_at, id
           ) AS pair_rank
    FROM follows
) AS legacy
WHERE legacy.pair_rank = 1
  AND NOT EXISTS (
      SELECT 1 FROM mopl_realtime.follows AS destination
      WHERE destination.follower_id = legacy.follower_id AND destination.followee_id = legacy.followee_id
  );

SET @copied_follows = ROW_COUNT();

INSERT INTO mopl_realtime.notifications (id, created_at, receiver_id, title, content, level)
SELECT legacy.id, legacy.created_at, legacy.receiver_id, legacy.title, legacy.content, legacy.level
FROM notifications AS legacy
LEFT JOIN mopl_realtime.notifications AS destination ON destination.id = legacy.id
WHERE destination.id IS NULL;

SET @copied_notifications = ROW_COUNT();

COMMIT;

SELECT @copied_follows AS copied_follows, @copied_notifications AS copied_notifications;
