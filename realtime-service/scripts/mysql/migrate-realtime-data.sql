START TRANSACTION;

INSERT INTO mopl_realtime.follows (id, created_at, follower_id, followee_id)
SELECT legacy.id, legacy.created_at, legacy.follower_id, legacy.followee_id
FROM follows AS legacy
LEFT JOIN mopl_realtime.follows AS destination ON destination.id = legacy.id
WHERE destination.id IS NULL;

SET @copied_follows = ROW_COUNT();

INSERT INTO mopl_realtime.notifications (id, created_at, receiver_id, title, content, level)
SELECT legacy.id, legacy.created_at, legacy.receiver_id, legacy.title, legacy.content, legacy.level
FROM notifications AS legacy
LEFT JOIN mopl_realtime.notifications AS destination ON destination.id = legacy.id
WHERE destination.id IS NULL;

SET @copied_notifications = ROW_COUNT();

COMMIT;

SELECT @copied_follows AS copied_follows, @copied_notifications AS copied_notifications;
