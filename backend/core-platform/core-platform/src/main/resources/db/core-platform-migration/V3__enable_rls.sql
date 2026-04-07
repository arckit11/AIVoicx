-- =============================================================================
-- Row-Level Security policies for tenant isolation
-- =============================================================================

ALTER TABLE users               ENABLE ROW LEVEL SECURITY;
ALTER TABLE sessions            ENABLE ROW LEVEL SECURITY;
ALTER TABLE conversation_turns  ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_memory         ENABLE ROW LEVEL SECURITY;
ALTER TABLE memory_snapshots    ENABLE ROW LEVEL SECURITY;
ALTER TABLE summaries           ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_users
    ON users FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::UUID);

CREATE POLICY tenant_sessions
    ON sessions FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::UUID);

CREATE POLICY tenant_conversation_turns
    ON conversation_turns FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::UUID);

CREATE POLICY tenant_user_memory
    ON user_memory FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::UUID);

CREATE POLICY tenant_memory_snapshots
    ON memory_snapshots FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::UUID);

CREATE POLICY tenant_summaries
    ON summaries FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::UUID);
