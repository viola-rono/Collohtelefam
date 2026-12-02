-- Telefam Owner Profiles & Sandboxed Media Uploads Schema (PostgreSQL 15+)
-- Enforces Row-Level Security (RLS) on every table, encrypted PII fields,
-- country trust isolation, and SHA-256 media fingerprints.

CREATE TABLE IF NOT EXISTS telefam_profiles (
    user_id                     UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    display_name_enc            TEXT NOT NULL,
    username                    VARCHAR(32) NOT NULL UNIQUE CHECK (username ~ '^[a-z0-9_]{3,20}$'),
    bio_enc                     TEXT NOT NULL DEFAULT '',
    gender                      VARCHAR(24) NOT NULL DEFAULT 'UNSPECIFIED'
                                CHECK (gender IN ('UNSPECIFIED', 'FEMALE', 'MALE', 'NON_BINARY', 'OTHER')),
    country_iso                 CHAR(2),
    verified_phone_country_iso  CHAR(2),
    phone_verified              BOOLEAN NOT NULL DEFAULT FALSE,
    country_trust_level         VARCHAR(24) NOT NULL DEFAULT 'UNVERIFIED'
                                CHECK (country_trust_level IN ('VERIFIED_PHONE', 'UNVERIFIED')),
    avatar_media_id             VARCHAR(80),
    background_media_ids_json   JSONB NOT NULL DEFAULT '[]'::jsonb,
    followers_count             INTEGER NOT NULL DEFAULT 0 CHECK (followers_count >= 0),
    following_count             INTEGER NOT NULL DEFAULT 0 CHECK (following_count >= 0),
    profile_version             BIGINT NOT NULL DEFAULT 1,
    updated_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telefam_profiles_username ON telefam_profiles (LOWER(username));

CREATE TABLE IF NOT EXISTS telefam_media_objects (
    media_id            VARCHAR(80) PRIMARY KEY CHECK (media_id ~ '^(av|bg)_[0-9a-f-]{36}_[0-9a-f]{12}\.jpg$'),
    user_id             UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    media_type          VARCHAR(16) NOT NULL CHECK (media_type IN ('AVATAR', 'BACKGROUND')),
    slot_index          INTEGER NOT NULL DEFAULT 0 CHECK (slot_index >= 0 AND slot_index < 5),
    sanitized_sha256    CHAR(64) NOT NULL,
    byte_size           INTEGER NOT NULL CHECK (byte_size > 0 AND byte_size <= 1048576),
    width               INTEGER NOT NULL CHECK (width > 0 AND width <= 1440),
    height              INTEGER NOT NULL CHECK (height > 0 AND height <= 1440),
    mime_type           VARCHAR(32) NOT NULL DEFAULT 'image/jpeg',
    storage_key         VARCHAR(160) NOT NULL UNIQUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telefam_media_user ON telefam_media_objects (user_id, media_type, created_at DESC);

ALTER TABLE telefam_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_profiles FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_media_objects ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_media_objects FORCE ROW LEVEL SECURITY;

CREATE POLICY p_profiles_service ON telefam_profiles
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_profiles_self_read ON telefam_profiles
    FOR SELECT TO telefam_client_role
    USING (user_id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_media_service ON telefam_media_objects
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_media_self_read ON telefam_media_objects
    FOR SELECT TO telefam_client_role
    USING (user_id::text = current_setting('app.current_user_id', true));
