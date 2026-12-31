CREATE TABLE playlists (
    id BINARY(16) NOT NULL,
    owner_id BINARY(16) NOT NULL,
    title VARCHAR(150) NOT NULL,
    description VARCHAR(500) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,

    PRIMARY KEY (id),
    -- 빈 문자열과 공백만 있는 값은 차단한다.
    CONSTRAINT ck_playlists_title CHECK (CHAR_LENGTH(TRIM(title)) > 0),
    CONSTRAINT ck_playlists_description CHECK (CHAR_LENGTH(TRIM(description)) > 0),
    -- 전체 목록과 소유자별 목록 모두 updated_at이 같을 때 id로 커서 순서를 결정한다.
    INDEX idx_playlists_updated_at (updated_at, id),
    INDEX idx_playlists_owner_updated_at (owner_id, updated_at, id)
);

CREATE TABLE subscriptions (
    id BINARY(16) NOT NULL,
    playlist_id BINARY(16) NOT NULL,
    subscriber_id BINARY(16) NOT NULL,
    created_at DATETIME(6) NOT NULL,

    PRIMARY KEY (id),
    CONSTRAINT fk_subscriptions_playlist FOREIGN KEY (playlist_id) REFERENCES playlists(id) ON DELETE CASCADE,
    CONSTRAINT uk_subscriptions_playlist_subscriber UNIQUE (playlist_id, subscriber_id),
    -- 구독자별 playlist_id를 조회한다.
    INDEX idx_subscriptions_subscriber_playlist (subscriber_id, playlist_id)
);

CREATE TABLE playlist_contents (
    id BINARY(16) NOT NULL,
    playlist_id BINARY(16) NOT NULL,
    content_id BINARY(16) NOT NULL,
    created_at DATETIME(6) NOT NULL,

    PRIMARY KEY (id),
    CONSTRAINT fk_playlist_contents_playlist FOREIGN KEY (playlist_id) REFERENCES playlists(id) ON DELETE CASCADE,
    CONSTRAINT fk_playlist_contents_content FOREIGN KEY (content_id) REFERENCES contents(id),
    CONSTRAINT uk_playlist_contents_playlist_content UNIQUE (playlist_id, content_id),
    INDEX idx_playlist_contents_content (content_id)
);
