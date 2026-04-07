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

-- Enable RLS on all tenant-scoped tables in identity_schema
ALTER TABLE identity_schema.users               ENABLE ROW LEVEL SECURITY;

-- Enable RLS on all tenant-scoped tables in core_schema
ALTER TABLE core_schema.session                 ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_schema.conversation_turn       ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_schema.memory_context          ENABLE ROW LEVEL SECURITY;

-- Tenant isolation policies (SELECT, INSERT, UPDATE, DELETE)
CREATE POLICY tenant_users
    ON identity_schema.users FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::UUID);

CREATE POLICY tenant_sessions
    ON core_schema.session FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::UUID);

CREATE POLICY tenant_conversation_turns
    ON core_schema.conversation_turn FOR ALL
    USING (session_id IN (SELECT session_id FROM core_schema.session WHERE tenant_id = current_setting('app.tenant_id')::UUID));

CREATE POLICY tenant_memory_context
    ON core_schema.memory_context FOR ALL
    USING (session_id IN (SELECT session_id FROM core_schema.session WHERE tenant_id = current_setting('app.tenant_id')::UUID));
