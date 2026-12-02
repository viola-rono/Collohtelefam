-- Telefam Contacts, Follow Graph, Subscribers, Private Nicknames, Blocks, Safety Reports & Bot Risk Events
-- PostgreSQL 15+ with strict Row-Level Security (RLS) on every table.

ALTER TABLE telefam_profiles
    ADD COLUMN IF NOT EXISTS subscribers_count INTEGER NOT NULL DEFAULT 0 CHECK (subscribers_count >= 0);

CREATE TABLE IF NOT EXISTS telefam_follows (
    follower_id     UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    target_id       UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (follower_id, target_id),
    CHECK (follower_id <> target_id)
);

CREATE INDEX IF NOT EXISTS idx_telefam_follows_target ON telefam_follows (target_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_telefam_follows_follower ON telefam_follows (follower_id, created_at DESC);

CREATE TABLE IF NOT EXISTS telefam_subscriptions (
    subscriber_id   UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    creator_id      UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    tier            VARCHAR(24) NOT NULL DEFAULT 'STANDARD',
    status          VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'CANCELLED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (subscriber_id, creator_id),
    CHECK (subscriber_id <> creator_id)
);

CREATE INDEX IF NOT EXISTS idx_telefam_subs_creator ON telefam_subscriptions (creator_id, created_at DESC);

CREATE TABLE IF NOT EXISTS telefam_user_nicknames (
    owner_id        UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    target_id       UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    nickname_enc    TEXT NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (owner_id, target_id),
    CHECK (owner_id <> target_id)
);

CREATE TABLE IF NOT EXISTS telefam_user_blocks (
    blocker_id      UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    blocked_id      UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (blocker_id, blocked_id),
    CHECK (blocker_id <> blocked_id)
);

CREATE INDEX IF NOT EXISTS idx_telefam_blocks_blocked ON telefam_user_blocks (blocked_id);

CREATE TABLE IF NOT EXISTS telefam_user_reports (
    report_id       UUID PRIMARY KEY,
    reporter_id     UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    target_id       UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    reason_code     VARCHAR(32) NOT NULL
                    CHECK (reason_code IN ('SPAM_BOT', 'HARASSMENT', 'IMPERSONATION', 'INAPPROPRIATE', 'SCAM_FRAUD', 'OTHER')),
    details_enc     TEXT NOT NULL DEFAULT '',
    status          VARCHAR(24) NOT NULL DEFAULT 'SUBMITTED',
    risk_score      INTEGER NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (reporter_id <> target_id)
);

CREATE INDEX IF NOT EXISTS idx_telefam_reports_target ON telefam_user_reports (target_id, created_at DESC);

CREATE TABLE IF NOT EXISTS telefam_bot_risk_events (
    event_id        UUID PRIMARY KEY,
    user_id         UUID REFERENCES telefam_users(id) ON DELETE SET NULL,
    device_fp_hash  VARCHAR(64) NOT NULL,
    ip_fp_hash      VARCHAR(64) NOT NULL,
    signal_type     VARCHAR(48) NOT NULL,
    score_delta     INTEGER NOT NULL,
    total_score     INTEGER NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telefam_bot_risk_user ON telefam_bot_risk_events (user_id, created_at DESC);

ALTER TABLE telefam_follows ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_follows FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_subscriptions ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_subscriptions FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_user_nicknames ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_user_nicknames FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_user_blocks ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_user_blocks FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_user_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_user_reports FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_bot_risk_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_bot_risk_events FORCE ROW LEVEL SECURITY;

CREATE POLICY p_follows_service ON telefam_follows
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_subs_service ON telefam_subscriptions
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_nicknames_service ON telefam_user_nicknames
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_nicknames_owner_only ON telefam_user_nicknames
    FOR ALL TO telefam_client_role
    USING (owner_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (owner_id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_blocks_service ON telefam_user_blocks
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_blocks_owner_only ON telefam_user_blocks
    FOR ALL TO telefam_client_role
    USING (blocker_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (blocker_id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_reports_service ON telefam_user_reports
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_bot_risk_service ON telefam_bot_risk_events
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');
