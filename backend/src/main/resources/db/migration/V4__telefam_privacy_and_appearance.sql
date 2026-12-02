-- Telefam User Privacy Settings & Theme/Bubble Appearance Preferences
-- PostgreSQL 15+ with strict Row-Level Security (RLS) on every table.

CREATE TABLE IF NOT EXISTS telefam_user_privacy_settings (
    user_id             UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    who_can_screenshot  VARCHAR(16) NOT NULL DEFAULT 'ANYONE' CHECK (who_can_screenshot IN ('ANYONE', 'NOBODY')),
    online_indicators   VARCHAR(16) NOT NULL DEFAULT 'ANYONE' CHECK (online_indicators IN ('ANYONE', 'NOBODY')),
    typing_indicators   VARCHAR(16) NOT NULL DEFAULT 'ANYONE' CHECK (typing_indicators IN ('ANYONE', 'NOBODY')),
    read_receipt        BOOLEAN NOT NULL DEFAULT TRUE,
    forward_message     VARCHAR(16) NOT NULL DEFAULT 'ANYONE' CHECK (forward_message IN ('ANYONE', 'NOBODY')),
    copy_message        VARCHAR(16) NOT NULL DEFAULT 'ANYONE' CHECK (copy_message IN ('ANYONE', 'NOBODY')),
    save_media          VARCHAR(16) NOT NULL DEFAULT 'ANYONE' CHECK (save_media IN ('ANYONE', 'NOBODY')),
    message_request     BOOLEAN NOT NULL DEFAULT TRUE,
    allow_calls         VARCHAR(16) NOT NULL DEFAULT 'ANYONE' CHECK (allow_calls IN ('ANYONE', 'NOBODY')),
    settings_version    BIGINT NOT NULL DEFAULT 1,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS telefam_user_appearance_settings (
    user_id             UUID PRIMARY KEY REFERENCES telefam_users(id) ON DELETE CASCADE,
    theme_id            VARCHAR(64) NOT NULL DEFAULT 'classic_crimson',
    bubble_color_id     VARCHAR(64) NOT NULL DEFAULT 'crimson_classic',
    appearance_version  BIGINT NOT NULL DEFAULT 1,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE telefam_user_privacy_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_user_privacy_settings FORCE ROW LEVEL SECURITY;

ALTER TABLE telefam_user_appearance_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE telefam_user_appearance_settings FORCE ROW LEVEL SECURITY;

CREATE POLICY p_privacy_settings_service ON telefam_user_privacy_settings
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_privacy_settings_owner_only ON telefam_user_privacy_settings
    FOR ALL TO telefam_client_role
    USING (user_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (user_id::text = current_setting('app.current_user_id', true));

CREATE POLICY p_appearance_settings_service ON telefam_user_appearance_settings
    USING (current_setting('app.service_role', true) = 'telefam_backend')
    WITH CHECK (current_setting('app.service_role', true) = 'telefam_backend');

CREATE POLICY p_appearance_settings_owner_only ON telefam_user_appearance_settings
    FOR ALL TO telefam_client_role
    USING (user_id::text = current_setting('app.current_user_id', true))
    WITH CHECK (user_id::text = current_setting('app.current_user_id', true));
