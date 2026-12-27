CREATE TABLE IF NOT EXISTS api_keys (
    id           UUID PRIMARY KEY,
    owner_id     UUID         NOT NULL,
    owner_email  VARCHAR(255) NOT NULL,
    name         VARCHAR(100) NOT NULL,
    key_prefix   VARCHAR(16)  NOT NULL,
    key_hash     VARCHAR(64)  NOT NULL UNIQUE,
    roles        VARCHAR(255) NOT NULL DEFAULT 'ROLE_TEACHER',
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    expires_at   TIMESTAMPTZ,
    last_used_at TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_api_keys_key_hash ON api_keys (key_hash);
CREATE INDEX IF NOT EXISTS idx_api_keys_owner_id ON api_keys (owner_id);
