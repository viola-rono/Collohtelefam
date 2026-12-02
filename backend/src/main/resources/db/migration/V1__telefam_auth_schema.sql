-- Telefam Authentication & Fraud-Prevention Schema (PostgreSQL 15+)
-- Enforces Row-Level Security (RLS) on every table, immutable audit logs,
-- device/IP fingerprinting, escalating OTP cooldowns, and rate-limit buckets.

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Dedicated least-privilege database roles
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'telefam_service_role') THEN
        CREATE ROLE telefam_service_role NOLOGIN;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'telefam_client_role') THEN
        CREATE ROLE telefam_client_role NOLOGIN;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'telefam_auditor_role') THEN
        CREATE ROLE telefam_auditor_role NOLOGIN;
    END IF;
END $$;

-- 1. Users table
CREATE TABLE IF NOT EXISTS telefam_users (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    phone_hash          CHAR(64) UNIQUE,
    phone_encrypted     TEXT,
    country_iso         CHAR(2),
    google_sub_hash     CHAR(64) UNIQUE,
    apple_sub_hash      CHAR(64) UNIQUE,
    email_encrypted     TEXT,
    status              VARCHAR(24) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'LOCKED', 'SUSPENDED')),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telefam_users_phone_hash ON telefam_users (phone_hash) WHERE phone_hash IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_telefam_users_google_hash ON telefam_users (google_sub_hash) WHERE google_sub_hash IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_telefam_users_apple_hash ON telefam_users (apple_sub_hash) WHERE apple_sub_hash IS NOT NULL;

-- 2. Device Fingerprints table
CREATE TABLE IF NOT EXISTS telefam_device_fingerprints (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    device_fp_hash      CHAR(64) NOT NULL UNIQUE,
    platform            VARCHAR(32) NOT NULL,
    app_version         VARCHAR(32) NOT NULL,
    risk_score          INTEGER NOT NULL DEFAULT 0 CHECK (risk_score >= 0 AND risk_score <= 100),
    blocked_until       TIMESTAMPTZ,
    first_seen_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_seen_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telefam_device_fp_blocked ON telefam_device_fingerprints (device_fp_hash, blocked_until);

-- 3. IP Fingerprints table
CREATE TABLE IF NOT EXISTS telefam_ip_fingerprints (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ip_hash             CHAR(64) NOT NULL UNIQUE,
    ip_subnet_hash      CHAR(64) NOT NULL,
    risk_score          INTEGER NOT NULL DEFAULT 0 CHECK (risk_score >= 0 AND risk_score <= 100),
    window_req_count    INTEGER NOT NULL DEFAULT 0,
    blocked_until       TIMESTAMPTZ,
    first_seen_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_seen_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telefam_ip_subnet ON telefam_ip_fingerprints (ip_subnet_hash, last_seen_at DESC);

-- 4. Escalating OTP Cooldown State (enforced per phone, device, and IP)
CREATE TABLE IF NOT EXISTS telefam_cooldown_state (
    subject_key         VARCHAR(128) PRIMARY KEY,
    subject_type        VARCHAR(16) NOT NULL CHECK (subject_type IN ('PHONE', 'DEVICE', 'IP')),
    send_count          INTEGER NOT NULL DEFAULT 0,
    cooldown_seconds    BIGINT NOT NULL DEFAULT 60,
    cooldown_until      TIMESTAMPTZ NOT NULL,
    last_sent_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reset_at            TIMESTAMPTZ NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_telefam_cooldown_until ON telefam_cooldown_state (cooldown_until);

-- 5. OTP Challenges table (stores HMAC-SHA256 of OTP, never plaintext OTP)
CREATE TABLE IF NOT EXISTS telefam_otp_challenges (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    phone_hash          CHAR(64) NOT NULL,
    otp_hmac            CHAR(64) NOT NULL,
    send_attempt        INTEGER NOT NULL,
    verify_attempts     INTEGER NOT NULL DEFAULT 0,
    max_verify_attempts INTEGER NOT NULL DEFAULT 5,
    cooldown_until      TIMESTAMPTZ NOT NULL,
    expires_at          TIMESTAMPTZ NOT NULL,
    consumed_at         TIMESTAMPTZ,
    device_fp_hash      CHAR(64) NOT NULL,
    ip_fp_hash          CHAR(64) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telefam_otp_active ON telefam_otp_challenges (phone_hash, expires_at DESC) WHERE consumed_at IS NULL;

-- 6. Server-Side Rate Limit Buckets
CREATE TABLE IF NOT EXISTS telefam_rate_limit_buckets (
    bucket_key          VARCHAR(160) PRIMARY KEY,
    request_count       INTEGER NOT NULL DEFAULT 0,
    window_start        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    window_reset_at     TIMESTAMPTZ NOT NULL,
    violation_count     INTEGER NOT NULL DEFAULT 0
);

-- 7. Authenticated Sessions & Refresh Token Families table
CREATE TABLE IF NOT EXISTS telefam_sessions (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                 UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    token_hash              CHAR(64) NOT NULL UNIQUE,
    refresh_token_hash      CHAR(64) NOT NULL UNIQUE,
    token_family_id         UUID NOT NULL DEFAULT gen_random_uuid(),
    parent_refresh_hash     CHAR(64),
    device_fp_hash          CHAR(64) NOT NULL,
    ip_fp_hash              CHAR(64) NOT NULL,
    expires_at              TIMESTAMPTZ NOT NULL,
    refresh_expires_at      TIMESTAMPTZ NOT NULL,
    refresh_rotated_at      TIMESTAMPTZ,
    revoked_at              TIMESTAMPTZ,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telefam_sessions_user ON telefam_sessions (user_id, expires_at DESC);
CREATE INDEX IF NOT EXISTS idx_telefam_sessions_refresh ON telefam_sessions (refresh_token_hash) WHERE revoked_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_telefam_sessions_family ON telefam_sessions (token_family_id);

-- 8. Immutable Compliance Audit Logs (backend write-only, auditor read-only)
CREATE TABLE IF NOT EXISTS telefam_audit_logs (
    id                  BIGSERIAL PRIMARY KEY,
    event_id            UUID NOT NULL DEFAULT gen_random_uuid(),
    user_id             UUID,
    action              VARCHAR(64) NOT NULL,
    outcome             VARCHAR(24) NOT NULL CHECK (outcome IN ('SUCCESS', 'DENIED', 'RATE_LIMITED', 'BLOCKED', 'ERROR')),
    phone_hash          CHAR(64),
    device_fp_hash      CHAR(64),
    ip_fp_hash          CHAR(64),
    risk_score          INTEGER NOT NULL DEFAULT 0,
    metadata_json       JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telefam_audit_created ON telefam_audit_logs (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_telefam_audit_device ON telefam_audit_logs (device_fp_hash, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_telefam_audit_ip ON telefam_audit_logs (ip_fp_hash, created_at DESC);

-- Prevent UPDATE or DELETE on telefam_audit_logs for strict audit compliance
CREATE OR REPLACE FUNCTION telefam_prevent_audit_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Telefam audit logs are immutable and cannot be modified or deleted';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_telefam_audit_immutable ON telefam_audit_logs;
CREATE TRIGGER trg_telefam_audit_immutable
    BEFORE UPDATE OR DELETE ON telefam_audit_logs
    FOR EACH ROW EXECUTE FUNCTION telefam_prevent_audit_mutation();

-- ============================================================================
-- ROW-LEVEL SECURITY (RLS) POLICIES ON ALL TABLES
-- ============================================================================
ALTER TABLE telefam_users ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_users FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_device_fingerprints ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_device_fingerprints FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_ip_fingerprints ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_ip_fingerprints FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_cooldown_state ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_cooldown_state FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_otp_challenges ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_otp_challenges FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_rate_limit_buckets ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_rate_limit_buckets FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_sessions FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_audit_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_audit_logs FORCE ROW LEVEL SECURITY;

-- Service role full controlled access (backend Ktor server sets app.service_role = 'telefam_backend')
CREATE POLICY p_users_service ON telefam_users
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_users_self_read ON telefam_users
    FOR SELECT TO telefam_client_role
    USING (id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_device_fp_service ON telefam_device_fingerprints
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_ip_fp_service ON telefam_ip_fingerprints
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_cooldown_service ON telefam_cooldown_state
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_otp_challenges_service ON telefam_otp_challenges
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_rate_limits_service ON telefam_rate_limit_buckets
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_sessions_service ON telefam_sessions
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_sessions_self_read ON telefam_sessions
    FOR SELECT TO telefam_client_role
    USING (
        user_id::text = current_setting('app.current_user_id', true)
        AND device_fp_hash = current_setting('app.current_device_fp', true)
    );

-- Audit logs: backend can INSERT only; auditor can SELECT only; clients have zero access
CREATE POLICY p_audit_backend_insert ON telefam_audit_logs
    FOR INSERT
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_audit_auditor_select ON telefam_audit_logs
    FOR SELECT TO telefam_auditor_role
    USING (true);
