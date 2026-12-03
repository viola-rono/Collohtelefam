-- Telefam End-to-End Encryption (libsignal) Key Bundles, Zero-Knowledge Backups & E2EE Chat Tables
-- PostgreSQL 15+ with strict Row-Level Security (RLS) on every table.

CREATE TABLE IF NOT EXISTS telefam_e2ee_key_bundles (
    user_id                 UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    registration_id         INTEGER NOT NULL,
    device_id               INTEGER NOT NULL DEFAULT 1,
    identity_key_b64        TEXT NOT NULL,
    signed_prekey_id        INTEGER NOT NULL,
    signed_prekey_b64       TEXT NOT NULL,
    signed_prekey_sig_b64   TEXT NOT NULL,
    kyber_prekey_id         INTEGER NOT NULL DEFAULT 1,
    kyber_prekey_b64        TEXT NOT NULL DEFAULT '',
    kyber_prekey_sig_b64    TEXT NOT NULL DEFAULT '',
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS telefam_e2ee_prekeys (
    user_id         UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    prekey_id       INTEGER NOT NULL,
    prekey_b64      TEXT NOT NULL,
    consumed        BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, prekey_id)
);

CREATE TABLE IF NOT EXISTS telefam_e2ee_key_backups (
    user_id             UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    wrapped_payload_b64 TEXT NOT NULL,
    nonce_b64           TEXT NOT NULL,
    tag_b64             TEXT NOT NULL,
    salt_b64            TEXT NOT NULL,
    kdf_iterations      INTEGER NOT NULL DEFAULT 10000,
    key_version         BIGINT NOT NULL DEFAULT 1,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS telefam_chat_conversations (
    conversation_id         VARCHAR(128) PRIMARY KEY,
    user_a_id               UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    user_b_id               UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    last_message_id         VARCHAR(128),
    last_message_at_ms      BIGINT NOT NULL DEFAULT 0,
    mute_a_until_ms         BIGINT NOT NULL DEFAULT 0,
    mute_b_until_ms         BIGINT NOT NULL DEFAULT 0,
    disappearing_ttl_sec    BIGINT NOT NULL DEFAULT 0,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_chat_conv_users ON telefam_chat_conversations(user_a_id, user_b_id, last_message_at_ms DESC);

CREATE TABLE IF NOT EXISTS telefam_chat_messages (
    message_id              VARCHAR(128) PRIMARY KEY,
    conversation_id         VARCHAR(128) NOT NULL REFERENCES telefam_chat_conversations(conversation_id) ON DELETE CASCADE,
    sender_id               UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    recipient_id            UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    ciphertext_type         INTEGER NOT NULL DEFAULT 3,
    ciphertext_b64          TEXT NOT NULL,
    sender_device_id        INTEGER NOT NULL DEFAULT 1,
    reply_to_message_id     VARCHAR(128),
    content_kind            VARCHAR(24) NOT NULL DEFAULT 'TEXT',
    disappearing_ttl_sec    BIGINT NOT NULL DEFAULT 0,
    expires_at_ms           BIGINT,
    delivered_at_ms         BIGINT,
    read_at_ms              BIGINT,
    created_at_ms           BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_chat_msgs_conv_time ON telefam_chat_messages(conversation_id, created_at_ms ASC);

ALTER TABLE telefam_e2ee_key_bundles ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_e2ee_key_bundles FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_e2ee_prekeys ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_e2ee_prekeys FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_e2ee_key_backups ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_e2ee_key_backups FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_chat_conversations ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_chat_conversations FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_chat_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_chat_messages FORCE ROW LEVEL SECURITY;

CREATE POLICY p_e2ee_bundles_service ON telefam_e2ee_key_bundles
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_e2ee_bundles_read ON telefam_e2ee_key_bundles
    FOR SELECT TO telefam_client_role
    USING (true);

CREATE POLICY p_e2ee_bundles_owner_write ON telefam_e2ee_key_bundles
    FOR ALL TO telefam_client_role
    USING (user_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (user_id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_e2ee_prekeys_service ON telefam_e2ee_prekeys
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_e2ee_backups_service ON telefam_e2ee_key_backups
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_e2ee_backups_owner_only ON telefam_e2ee_key_backups
    FOR ALL TO telefam_client_role
    USING (user_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (user_id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_chat_conv_service ON telefam_chat_conversations
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_chat_conv_participants ON telefam_chat_conversations
    FOR ALL TO telefam_client_role
    USING (user_a_id::text = current_setting('app.current_user_id', true) OR user_b_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (user_a_id::text = current_setting('app.current_user_id', true) OR user_b_id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_chat_msgs_service ON telefam_chat_messages
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_chat_msgs_participants ON telefam_chat_messages
    FOR ALL TO telefam_client_role
    USING (sender_id::text = current_setting('app.current_user_id', true) OR recipient_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (sender_id::text = current_setting('app.current_user_id', true));
