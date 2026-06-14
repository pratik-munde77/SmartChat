ALTER TABLE messages
    ADD COLUMN media_url VARCHAR(1000),
    ADD COLUMN media_type VARCHAR(20) DEFAULT 'TEXT',
    ADD COLUMN mime_type VARCHAR(100);

UPDATE messages SET media_type = 'TEXT' WHERE media_type IS NULL;

CREATE TABLE device_tokens (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token VARCHAR(500) NOT NULL,
    platform VARCHAR(20) NOT NULL DEFAULT 'ANDROID',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, token)
);

CREATE INDEX idx_device_tokens_user_id ON device_tokens(user_id);
