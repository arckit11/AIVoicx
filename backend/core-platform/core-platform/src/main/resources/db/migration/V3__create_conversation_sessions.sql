-- =============================================================================
-- V3__create_conversation_sessions.sql
-- Multi-turn conversation session management table
-- =============================================================================

CREATE TABLE conversation_sessions (
    session_id      UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id       UUID         NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id         VARCHAR(255) NOT NULL,
    channel         VARCHAR(32)  NOT NULL CHECK (channel IN ('voice', 'text')),
    status          VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    correlation_id  UUID         NOT NULL,
    metadata        JSONB        NOT NULL DEFAULT '{}',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Performance indexes
CREATE INDEX idx_conv_sessions_tenant    ON conversation_sessions (tenant_id);
CREATE INDEX idx_conv_sessions_status    ON conversation_sessions (status);
CREATE INDEX idx_conv_sessions_user      ON conversation_sessions (tenant_id, user_id);
CREATE INDEX idx_conv_sessions_created   ON conversation_sessions (created_at);

-- Row-level security for multi-tenant isolation
ALTER TABLE conversation_sessions ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_conversation_sessions
    ON conversation_sessions FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::UUID);
