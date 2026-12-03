-- Telefam runtime persistence, deliberately isolated from the legacy public schema.
-- Apply only this migration on the verified production database. Do not run V1-V5 there:
-- their telefam_users / telefam_chat_* assumptions conflict with the existing telefam_accounts schema.

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'telefam_api_runtime') THEN
        RAISE EXCEPTION 'Required restricted role telefam_api_runtime does not exist';
    END IF;
    IF EXISTS (
        SELECT 1 FROM pg_roles
        WHERE rolname = 'telefam_api_runtime'
          AND (rolsuper OR rolcreatedb OR rolcreaterole OR rolbypassrls)
    ) THEN
        RAISE EXCEPTION 'telefam_api_runtime must be a non-privileged, non-BYPASSRLS role';
    END IF;
END
$$;

CREATE SCHEMA IF NOT EXISTS telefam_backend;
REVOKE ALL ON SCHEMA telefam_backend FROM PUBLIC;
GRANT USAGE ON SCHEMA telefam_backend TO telefam_api_runtime;

CREATE TABLE IF NOT EXISTS telefam_backend.schema_migrations (
    migration_id TEXT PRIMARY KEY,
    applied_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
ALTER TABLE telefam_backend.schema_migrations ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_backend.schema_migrations FORCE ROW LEVEL SECURITY;

CREATE TABLE IF NOT EXISTS telefam_backend.state (
    state_key TEXT PRIMARY KEY CHECK (state_key = 'primary'),
    state_json JSONB NOT NULL,
    revision BIGINT NOT NULL DEFAULT 1 CHECK (revision > 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_telefam_backend_state_updated
    ON telefam_backend.state (updated_at DESC);
ALTER TABLE telefam_backend.state ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_backend.state FORCE ROW LEVEL SECURITY;

CREATE TABLE IF NOT EXISTS telefam_backend.media (
    media_id TEXT PRIMARY KEY,
    owner_user_id TEXT NOT NULL,
    media_type TEXT NOT NULL CHECK (media_type IN ('AVATAR', 'BACKGROUND')),
    slot_index SMALLINT NOT NULL CHECK (slot_index BETWEEN 0 AND 4),
    sha256 CHAR(64) NOT NULL,
    width INTEGER NOT NULL CHECK (width > 0),
    height INTEGER NOT NULL CHECK (height > 0),
    content BYTEA NOT NULL CHECK (octet_length(content) BETWEEN 32 AND 1000000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_telefam_backend_media_owner
    ON telefam_backend.media (owner_user_id, created_at DESC);
ALTER TABLE telefam_backend.media ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_backend.media FORCE ROW LEVEL SECURITY;

CREATE TABLE IF NOT EXISTS telefam_backend.audit_logs (
    event_id UUID PRIMARY KEY,
    user_id TEXT,
    action VARCHAR(64) NOT NULL,
    outcome VARCHAR(24) NOT NULL CHECK (outcome IN ('SUCCESS', 'DENIED', 'RATE_LIMITED', 'BLOCKED', 'ERROR')),
    phone_hash CHAR(64),
    device_fp_hash CHAR(64),
    ip_fp_hash CHAR(64),
    risk_score INTEGER NOT NULL DEFAULT 0 CHECK (risk_score BETWEEN 0 AND 100),
    metadata_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_telefam_backend_audit_created
    ON telefam_backend.audit_logs (created_at DESC);
ALTER TABLE telefam_backend.audit_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_backend.audit_logs FORCE ROW LEVEL SECURITY;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_policies
        WHERE schemaname = 'telefam_backend' AND tablename = 'state'
          AND policyname = 'runtime_state_all'
    ) THEN
        EXECUTE 'CREATE POLICY runtime_state_all ON telefam_backend.state FOR ALL TO telefam_api_runtime USING (TRUE) WITH CHECK (TRUE)';
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_policies
        WHERE schemaname = 'telefam_backend' AND tablename = 'media'
          AND policyname = 'runtime_media_all'
    ) THEN
        EXECUTE 'CREATE POLICY runtime_media_all ON telefam_backend.media FOR ALL TO telefam_api_runtime USING (TRUE) WITH CHECK (TRUE)';
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_policies
        WHERE schemaname = 'telefam_backend' AND tablename = 'audit_logs'
          AND policyname = 'runtime_audit_insert'
    ) THEN
        EXECUTE 'CREATE POLICY runtime_audit_insert ON telefam_backend.audit_logs FOR INSERT TO telefam_api_runtime WITH CHECK (TRUE)';
    END IF;
END
$$;

DO $$
BEGIN
    EXECUTE format('GRANT CONNECT ON DATABASE %I TO telefam_api_runtime', current_database());
END
$$;
GRANT SELECT, INSERT, UPDATE, DELETE ON telefam_backend.state, telefam_backend.media TO telefam_api_runtime;
GRANT INSERT ON telefam_backend.audit_logs TO telefam_api_runtime;

INSERT INTO telefam_backend.schema_migrations (migration_id)
VALUES ('legacy-compatible-1-backend-runtime-storage')
ON CONFLICT (migration_id) DO NOTHING;
