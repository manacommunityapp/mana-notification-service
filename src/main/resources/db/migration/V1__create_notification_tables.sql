-- Flyway V1 Migration for mana-community-notification

CREATE TABLE notifications (
    id              BIGSERIAL PRIMARY KEY,
    community_id    BIGINT NOT NULL,
    user_id         BIGINT NOT NULL,
    type            VARCHAR(60) NOT NULL,
    category        VARCHAR(30) NOT NULL,
    priority        VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    title           VARCHAR(255) NOT NULL,
    body            TEXT,
    icon            VARCHAR(255),
    action_url      VARCHAR(1024),
    reference_type  VARCHAR(50),
    reference_id    BIGINT,
    is_read         BOOLEAN NOT NULL DEFAULT FALSE,
    read_at         TIMESTAMPTZ,
    is_dismissed    BOOLEAN NOT NULL DEFAULT FALSE,
    metadata_json   TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notif_user_read    ON notifications (user_id, is_read);
CREATE INDEX idx_notif_user_created ON notifications (user_id, created_at);
CREATE INDEX idx_notif_community    ON notifications (community_id);
CREATE INDEX idx_notif_ref          ON notifications (reference_type, reference_id);
CREATE INDEX idx_notif_type         ON notifications (type);

CREATE TABLE notification_templates (
    id               BIGSERIAL PRIMARY KEY,
    community_id      BIGINT NOT NULL,
    code             VARCHAR(80) NOT NULL,
    name             VARCHAR(160) NOT NULL,
    subject_template VARCHAR(255) NOT NULL,
    html_content     TEXT NOT NULL,
    text_content     TEXT,
    layout_json      TEXT,
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ,
    CONSTRAINT uk_tpl_community_code UNIQUE (community_id, code)
);

CREATE TABLE notification_themes (
    id           BIGSERIAL PRIMARY KEY,
    community_id BIGINT NOT NULL,
    name         VARCHAR(160) NOT NULL,
    theme_json   TEXT NOT NULL,
    is_default   BOOLEAN NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ
);

CREATE TABLE user_notification_preferences (
    id                 BIGSERIAL PRIMARY KEY,
    community_id       BIGINT NOT NULL,
    user_id            BIGINT NOT NULL,
    email_enabled      BOOLEAN NOT NULL DEFAULT TRUE,
    in_app_enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    push_enabled       BOOLEAN NOT NULL DEFAULT TRUE,
    sms_enabled        BOOLEAN NOT NULL DEFAULT TRUE,
    sports_updates     BOOLEAN NOT NULL DEFAULT TRUE,
    event_reminders    BOOLEAN NOT NULL DEFAULT TRUE,
    community_posts    BOOLEAN NOT NULL DEFAULT TRUE,
    marketplace_alerts BOOLEAN NOT NULL DEFAULT TRUE,
    job_alerts         BOOLEAN NOT NULL DEFAULT TRUE,
    admin_alerts       BOOLEAN NOT NULL DEFAULT TRUE,
    weekly_digest      BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at         TIMESTAMPTZ,
    CONSTRAINT uk_user_pref UNIQUE (community_id, user_id)
);

CREATE TABLE notification_delivery_logs (
    id                  BIGSERIAL PRIMARY KEY,
    community_id        BIGINT NOT NULL,
    user_id             BIGINT,
    recipient           VARCHAR(255) NOT NULL,
    channel             VARCHAR(20) NOT NULL,
    template_code       VARCHAR(80),
    subject             VARCHAR(255),
    status              VARCHAR(20) NOT NULL,
    error_message       TEXT,
    provider_message_id VARCHAR(255),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_log_user    ON notification_delivery_logs (user_id);
CREATE INDEX idx_log_channel ON notification_delivery_logs (channel);
CREATE INDEX idx_log_status  ON notification_delivery_logs (status);
CREATE INDEX idx_log_created ON notification_delivery_logs (created_at);
