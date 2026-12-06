-- Telefam Extended Settings, Privacy Controls, Support Tickets, Policies, and Soft Deletion
-- PostgreSQL 15+ with strict Row-Level Security (RLS) on every table.

ALTER TABLE telefam_user_privacy_settings
    DROP CONSTRAINT IF EXISTS telefam_user_privacy_settings_who_can_screenshot_check,
    DROP CONSTRAINT IF EXISTS telefam_user_privacy_settings_online_indicators_check,
    DROP CONSTRAINT IF EXISTS telefam_user_privacy_settings_typing_indicators_check,
    DROP CONSTRAINT IF EXISTS telefam_user_privacy_settings_forward_message_check,
    DROP CONSTRAINT IF EXISTS telefam_user_privacy_settings_copy_message_check,
    DROP CONSTRAINT IF EXISTS telefam_user_privacy_settings_save_media_check,
    DROP CONSTRAINT IF EXISTS telefam_user_privacy_settings_allow_calls_check;

ALTER TABLE telefam_user_privacy_settings
    ADD COLUMN IF NOT EXISTS private_account BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS activity_status BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS who_can_see_videos VARCHAR(16) NOT NULL DEFAULT 'ANYONE',
    ADD COLUMN IF NOT EXISTS who_can_see_likes VARCHAR(16) NOT NULL DEFAULT 'ANYONE',
    ADD COLUMN IF NOT EXISTS who_can_comment VARCHAR(16) NOT NULL DEFAULT 'ANYONE',
    ADD COLUMN IF NOT EXISTS who_can_see_following VARCHAR(16) NOT NULL DEFAULT 'ANYONE',
    ADD COLUMN IF NOT EXISTS who_can_mention VARCHAR(16) NOT NULL DEFAULT 'ANYONE';

ALTER TABLE telefam_user_privacy_settings
    ADD CONSTRAINT chk_privacy_screenshot CHECK (who_can_screenshot IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_privacy_online CHECK (online_indicators IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_privacy_typing CHECK (typing_indicators IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_privacy_forward CHECK (forward_message IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_privacy_copy CHECK (copy_message IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_privacy_save CHECK (save_media IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_privacy_calls CHECK (allow_calls IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_privacy_videos CHECK (who_can_see_videos IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_privacy_likes CHECK (who_can_see_likes IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_privacy_comment CHECK (who_can_comment IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_privacy_following CHECK (who_can_see_following IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_privacy_mention CHECK (who_can_mention IN ('ANYONE', 'CONTACTS', 'NOBODY'));

CREATE TABLE IF NOT EXISTS telefam_user_notification_settings (
    user_id                 UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    push_enabled            BOOLEAN NOT NULL DEFAULT TRUE,
    direct_messages         BOOLEAN NOT NULL DEFAULT TRUE,
    mentions_and_replies    BOOLEAN NOT NULL DEFAULT TRUE,
    followers_and_friends   BOOLEAN NOT NULL DEFAULT TRUE,
    email_notifications     BOOLEAN NOT NULL DEFAULT FALSE,
    sms_notifications       BOOLEAN NOT NULL DEFAULT FALSE,
    sound_and_vibration     BOOLEAN NOT NULL DEFAULT TRUE,
    settings_version        BIGINT NOT NULL DEFAULT 1,
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS telefam_user_content_preferences (
    user_id                 UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    personalized_suggestions BOOLEAN NOT NULL DEFAULT TRUE,
    content_language        VARCHAR(16) NOT NULL DEFAULT 'en',
    video_quality           VARCHAR(16) NOT NULL DEFAULT 'AUTO' CHECK (video_quality IN ('AUTO', 'HIGH', 'DATA_SAVER')),
    autoplay_videos         BOOLEAN NOT NULL DEFAULT TRUE,
    reduce_sensitive_content BOOLEAN NOT NULL DEFAULT FALSE,
    prefs_version           BIGINT NOT NULL DEFAULT 1,
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS telefam_policy_acceptances (
    user_id                 UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    accepted_version        VARCHAR(32) NOT NULL DEFAULT '',
    accepted_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS telefam_problem_tickets (
    ticket_id               UUID PRIMARY KEY,
    user_id                 UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    category                VARCHAR(24) NOT NULL CHECK (category IN ('BUG', 'ACCOUNT', 'PRIVACY', 'SAFETY', 'FEEDBACK', 'OTHER')),
    subject_enc             TEXT NOT NULL,
    details_enc             TEXT NOT NULL,
    status                  VARCHAR(24) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_REVIEW', 'RESOLVED')),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telefam_problem_tickets_user_updated
    ON telefam_problem_tickets (user_id, updated_at DESC);

CREATE TABLE IF NOT EXISTS telefam_account_deletions (
    user_id                 UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    status                  VARCHAR(24) NOT NULL CHECK (status IN ('DELETION_PENDING', 'RECOVERED', 'PURGED')),
    verification_method     VARCHAR(24) NOT NULL CHECK (verification_method IN ('GOOGLE', 'APPLE', 'PHONE_OTP')),
    requested_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    permanent_delete_at     TIMESTAMPTZ NOT NULL,
    recovered_at            TIMESTAMPTZ NULL
);

ALTER TABLE telefam_user_notification_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_user_notification_settings FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_user_content_preferences ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_user_content_preferences FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_policy_acceptances ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_policy_acceptances FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_problem_tickets ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_problem_tickets FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_account_deletions ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_account_deletions FORCE ROW LEVEL SECURITY;

CREATE POLICY p_notif_settings_service ON telefam_user_notification_settings
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_notif_settings_owner_only ON telefam_user_notification_settings
    FOR ALL TO telefam_client_role
    USING (user_id::text = NULLIF(current_setting('app.current_user_id', true), ''))
    WITH CHECK (user_id::text = NULLIF(current_setting('app.current_user_id', true), ''));

CREATE POLICY p_content_prefs_service ON telefam_user_content_preferences
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_content_prefs_owner_only ON telefam_user_content_preferences
    FOR ALL TO telefam_client_role
    USING (user_id::text = NULLIF(current_setting('app.current_user_id', true), ''))
    WITH CHECK (user_id::text = NULLIF(current_setting('app.current_user_id', true), ''));

CREATE POLICY p_policy_acceptances_service ON telefam_policy_acceptances
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_policy_acceptances_owner_only ON telefam_policy_acceptances
    FOR ALL TO telefam_client_role
    USING (user_id::text = NULLIF(current_setting('app.current_user_id', true), ''))
    WITH CHECK (user_id::text = NULLIF(current_setting('app.current_user_id', true), ''));

CREATE POLICY p_problem_tickets_service ON telefam_problem_tickets
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_problem_tickets_owner_only ON telefam_problem_tickets
    FOR ALL TO telefam_client_role
    USING (user_id::text = NULLIF(current_setting('app.current_user_id', true), ''))
    WITH CHECK (user_id::text = NULLIF(current_setting('app.current_user_id', true), ''));

CREATE POLICY p_account_deletions_service ON telefam_account_deletions
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_account_deletions_owner_only ON telefam_account_deletions
    FOR ALL TO telefam_client_role
    USING (user_id::text = NULLIF(current_setting('app.current_user_id', true), ''))
    WITH CHECK (user_id::text = NULLIF(current_setting('app.current_user_id', true), ''));
