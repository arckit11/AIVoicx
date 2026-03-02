-- =============================================================================
-- enable_rls.sql
-- Row-Level Security policies for tenant isolation
--
-- HOW TO ACTIVATE:
-- 1. Create a non-superuser role for the application (e.g. app_user).
-- 2. Before each query, set the tenant context:
--      SET app.tenant_id = '<tenant-uuid>';
-- 3. RLS policies below will filter rows automatically.
--
-- NOTE: RLS does NOT apply to table owners or superusers.
--       The application connection must use a restricted role.
-- =============================================================================

-- Enable RLS on all tenant-scoped tables
ALTER TABLE users               ENABLE ROW LEVEL SECURITY;
ALTER TABLE sessions            ENABLE ROW LEVEL SECURITY;
ALTER TABLE conversation_turns  ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_memory         ENABLE ROW LEVEL SECURITY;
ALTER TABLE memory_snapshots    ENABLE ROW LEVEL SECURITY;
ALTER TABLE summaries           ENABLE ROW LEVEL SECURITY;

-- Tenant isolation policies (SELECT, INSERT, UPDATE, DELETE)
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
