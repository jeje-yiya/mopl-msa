CREATE TABLE conversations (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATETIME(6) NOT NULL,
    first_user_id BINARY(16) NOT NULL,
    second_user_id BINARY(16) NOT NULL,
    CONSTRAINT uk_conversations_pair UNIQUE (first_user_id, second_user_id),
    CONSTRAINT ck_conversations_order CHECK (first_user_id < second_user_id)
);
