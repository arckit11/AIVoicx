-- =============================================================================
-- Create conversation_sessions table used by ConversationSessionEntity
-- =============================================================================

CREATE TABLE IF NOT EXISTS conversation_sessions (
    session_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id      UUID         NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id        VARCHAR(255) NOT NULL,
    channel        VARCHAR(32)  NOT NULL,
    status         VARCHAR(32)  NOT NULL,
    correlation_id UUID         NOT NULL,
    metadata       JSONB        NOT NULL DEFAULT '{}'::jsonb,
    closed_at      TIMESTAMPTZ,
    close_reason   VARCHAR(255),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_conversation_sessions_tenant  ON conversation_sessions (tenant_id);
CREATE INDEX IF NOT EXISTS idx_conversation_sessions_user    ON conversation_sessions (user_id);
CREATE INDEX IF NOT EXISTS idx_conversation_sessions_created ON conversation_sessions (created_at);

-- Optional: enable row-level security for tenant isolation
ALTER TABLE conversation_sessions ENABLE ROW LEVEL SECURITY;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_policies
        WHERE schemaname = 'public'
          AND tablename = 'conversation_sessions'
          AND policyname = 'tenant_conversation_sessions'
    ) THEN
        CREATE POLICY tenant_conversation_sessions
            ON conversation_sessions FOR ALL
            USING (tenant_id = current_setting('app.tenant_id')::UUID);
    END IF;
END $$;
