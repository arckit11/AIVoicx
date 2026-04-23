ALTER TABLE execution_step_logs
    ADD COLUMN IF NOT EXISTS agent_version VARCHAR(64);

ALTER TABLE audit_events
    ADD COLUMN IF NOT EXISTS agent_version VARCHAR(64);

CREATE INDEX IF NOT EXISTS idx_execution_step_logs_agent_version
    ON execution_step_logs (agent_id, agent_version, timestamp);

CREATE INDEX IF NOT EXISTS idx_audit_events_agent_version
    ON audit_events (agent_id, agent_version, timestamp);
