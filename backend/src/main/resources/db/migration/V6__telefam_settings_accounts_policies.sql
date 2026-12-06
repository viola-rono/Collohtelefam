-- Telefam Extended Privacy, Notifications, Content Preferences, Policies, Support Tickets & Account Deletion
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
    ADD CONSTRAINT chk_priv_screenshot CHECK (who_can_screenshot IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_priv_online CHECK (online_indicators IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_priv_typing CHECK (typing_indicators IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_priv_forward CHECK (forward_message IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_priv_copy CHECK (copy_message IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_priv_save_media CHECK (save_media IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_priv_calls CHECK (allow_calls IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_priv_videos CHECK (who_can_see_videos IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_priv_likes CHECK (who_can_see_likes IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_priv_comment CHECK (who_can_comment IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_priv_following CHECK (who_can_see_following IN ('ANYONE', 'CONTACTS', 'NOBODY')),
    ADD CONSTRAINT chk_priv_mention CHECK (who_can_mention IN ('ANYONE', 'CONTACTS', 'NOBODY'));

CREATE TABLE IF NOT EXISTS telefam_user_notification_settings (
    user_id             UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    push_enabled        BOOLEAN NOT NULL DEFAULT TRUE,
    message_previews    BOOLEAN NOT NULL DEFAULT TRUE,
    email_enabled       BOOLEAN NOT NULL DEFAULT FALSE,
    sms_enabled         BOOLEAN NOT NULL DEFAULT FALSE,
    activity_alerts     BOOLEAN NOT NULL DEFAULT TRUE,
    sound_enabled       BOOLEAN NOT NULL DEFAULT TRUE,
    settings_version    BIGINT NOT NULL DEFAULT 1,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS telefam_user_content_preferences (
    user_id             UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    suggested_content   BOOLEAN NOT NULL DEFAULT TRUE,
    preferred_language  VARCHAR(16) NOT NULL DEFAULT 'en',
    video_quality       VARCHAR(16) NOT NULL DEFAULT 'AUTO' CHECK (video_quality IN ('AUTO', 'HIGH', 'DATA_SAVER')),
    autoplay_media      BOOLEAN NOT NULL DEFAULT TRUE,
    data_saver          BOOLEAN NOT NULL DEFAULT FALSE,
    prefs_version       BIGINT NOT NULL DEFAULT 1,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS telefam_user_policy_agreements (
    user_id             UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    tos_version         VARCHAR(32) NOT NULL,
    privacy_version     VARCHAR(32) NOT NULL,
    guidelines_version  VARCHAR(32) NOT NULL,
    agreed_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS telefam_support_tickets (
    ticket_id           UUID PRIMARY KEY,
    user_id             UUID NOT NULL REFERENCES telefam_users(id) ON DELETE CASCADE,
    category            VARCHAR(24) NOT NULL CHECK (category IN ('BUG', 'ACCOUNT', 'PRIVACY', 'ABUSE', 'OTHER')),
    subject             VARCHAR(120) NOT NULL,
    description_enc     TEXT NOT NULL,
    status              VARCHAR(24) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_REVIEW', 'RESOLVED')),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telefam_tickets_user_created
    ON telefam_support_tickets (user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS telefam_account_deletion_requests (
    user_id             UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    auth_method         VARCHAR(24) NOT NULL,
    status              VARCHAR(24) NOT NULL DEFAULT 'PENDING_DELETION' CHECK (status IN ('PENDING_DELETION', 'RECOVERED', 'PURGED')),
    requested_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    purge_after         TIMESTAMPTZ NOT NULL,
    recovered_at        TIMESTAMPTZ
);

ALTER TABLE telefam_user_notification_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_user_notification_settings FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_user_content_preferences ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_user_content_preferences FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_user_policy_agreements ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_user_policy_agreements FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_support_tickets ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_support_tickets FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_account_deletion_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_account_deletion_requests FORCE ROW LEVEL SECURITY;

CREATE POLICY p_notif_settings_service ON telefam_user_notification_settings
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_notif_settings_owner_only ON telefam_user_notification_settings
    FOR ALL TO telefam_client_role
    USING (user_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (user_id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_content_prefs_service ON telefam_user_content_preferences
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_content_prefs_owner_only ON telefam_user_content_preferences
    FOR ALL TO telefam_client_role
    USING (user_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (user_id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_policy_agree_service ON telefam_user_policy_agreements
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_policy_agree_owner_only ON telefam_user_policy_agreements
    FOR ALL TO telefam_client_role
    USING (user_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (user_id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_support_tickets_service ON telefam_support_tickets
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_support_tickets_owner_only ON telefam_support_tickets
    FOR ALL TO telefam_client_role
    USING (user_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (user_id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_deletion_req_service ON telefam_account_deletion_requests
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_deletion_req_owner_only ON telefam_account_deletion_requests
    FOR ALL TO telefam_client_role
    USING (user_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (user_id::text = current_setting('app.current_user_id', true));
