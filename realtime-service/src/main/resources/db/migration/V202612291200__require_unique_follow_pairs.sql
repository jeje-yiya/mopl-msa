CREATE UNIQUE INDEX uk_follows_follower_followee ON follows (follower_id, followee_id);
