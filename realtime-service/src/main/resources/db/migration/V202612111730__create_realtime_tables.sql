CREATE TABLE follows (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATETIME(6),
    follower_id BINARY(16),
    followee_id BINARY(16)
);

CREATE TABLE notifications (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATETIME(6),
    receiver_id BINARY(16),
    title VARCHAR(255),
    content VARCHAR(255),
    level ENUM('INFO', 'WARNING', 'ERROR')
);
