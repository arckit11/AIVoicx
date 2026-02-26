-- V1__init_schema.sql
-- We are not given existing schema, so this assumes conversation_turns is created or updated
-- To be safe, we use an idempotent approach if possible, but standard Flyway is strictly versioned.
-- Assuming we need to add the col to conversation_turns, memory_snapshots, and sessions

ALTER TABLE conversation_turns ADD COLUMN IF NOT EXISTS tenant_id VARCHAR(64) NOT NULL DEFAULT 'default_tenant';
ALTER TABLE conversation_turns ALTER COLUMN tenant_id DROP DEFAULT;
CREATE INDEX IF NOT EXISTS idx_conv_turns_tenant_session ON conversation_turns (tenant_id, session_id);

ALTER TABLE memory_snapshots ADD COLUMN IF NOT EXISTS tenant_id VARCHAR(64) NOT NULL DEFAULT 'default_tenant';
ALTER TABLE memory_snapshots ALTER COLUMN tenant_id DROP DEFAULT;
CREATE INDEX IF NOT EXISTS idx_mem_snapshots_tenant_session ON memory_snapshots (tenant_id, session_id);

ALTER TABLE sessions ADD COLUMN IF NOT EXISTS tenant_id VARCHAR(64) NOT NULL DEFAULT 'default_tenant';
ALTER TABLE sessions ALTER COLUMN tenant_id DROP DEFAULT;
CREATE INDEX IF NOT EXISTS idx_sessions_tenant_session ON sessions (tenant_id, session_id);

