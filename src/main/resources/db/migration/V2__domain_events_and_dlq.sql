-- Flyway V2 Migration: Domain Event Log & Dead Letter Queue for Central Orchestration

CREATE TABLE IF NOT EXISTS domain_event_logs (
    id              BIGSERIAL PRIMARY KEY,
    event_id        VARCHAR(128) NOT NULL,
    event_type      VARCHAR(64) NOT NULL,
    community_id    BIGINT NOT NULL,
    target_user_id  BIGINT,
    entity_type     VARCHAR(64),
    entity_id       VARCHAR(64),
    status          VARCHAR(32) NOT NULL DEFAULT 'INGESTED',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_event_id_type UNIQUE (event_id, event_type)
);

CREATE INDEX IF NOT EXISTS idx_event_community ON domain_event_logs (community_id);
CREATE INDEX IF NOT EXISTS idx_event_type      ON domain_event_logs (event_type);
CREATE INDEX IF NOT EXISTS idx_event_user      ON domain_event_logs (target_user_id);

CREATE TABLE IF NOT EXISTS notification_dead_letter_queue (
    id                  BIGSERIAL PRIMARY KEY,
    event_id            VARCHAR(128),
    community_id        BIGINT NOT NULL,
    user_id             BIGINT,
    channel             VARCHAR(30) NOT NULL,
    recipient           VARCHAR(255),
    payload_json        TEXT NOT NULL,
    failure_reason      TEXT,
    retry_count         INT NOT NULL DEFAULT 0,
    last_attempt_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved            BOOLEAN NOT NULL DEFAULT FALSE,
    resolved_at         TIMESTAMPTZ,
    resolution_notes    TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_dlq_community ON notification_dead_letter_queue (community_id);
CREATE INDEX IF NOT EXISTS idx_dlq_channel   ON notification_dead_letter_queue (channel);
CREATE INDEX IF NOT EXISTS idx_dlq_resolved  ON notification_dead_letter_queue (resolved);
CREATE INDEX IF NOT EXISTS idx_dlq_created   ON notification_dead_letter_queue (created_at);
