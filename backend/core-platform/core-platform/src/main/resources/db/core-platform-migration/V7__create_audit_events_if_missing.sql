CREATE TABLE IF NOT EXISTS audit_events (
    id             VARCHAR(64) PRIMARY KEY,
    execution_id   VARCHAR(255),
    session_id     VARCHAR(255) NOT NULL,
    tenant_id      VARCHAR(255),
    agent_id       VARCHAR(255) NOT NULL,
    event_category VARCHAR(64) NOT NULL,
    event_type     VARCHAR(255) NOT NULL,
    step_name      VARCHAR(255) NOT NULL,
    timestamp      TIMESTAMPTZ NOT NULL DEFAULT now(),
    status         VARCHAR(64) NOT NULL,
    input_payload  TEXT,
    output_payload TEXT,
    metadata       TEXT
);

CREATE INDEX IF NOT EXISTS idx_audit_events_execution_id ON audit_events (execution_id, timestamp);
CREATE INDEX IF NOT EXISTS idx_audit_events_session_id ON audit_events (session_id, timestamp);
CREATE INDEX IF NOT EXISTS idx_audit_events_agent_id ON audit_events (agent_id, timestamp);
CREATE INDEX IF NOT EXISTS idx_audit_events_category_type ON audit_events (event_category, event_type, timestamp);

CREATE OR REPLACE FUNCTION prevent_audit_event_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'audit_events is append-only and immutable';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS audit_events_no_update ON audit_events;
CREATE TRIGGER audit_events_no_update
BEFORE UPDATE ON audit_events
FOR EACH ROW
EXECUTE FUNCTION prevent_audit_event_mutation();

DROP TRIGGER IF EXISTS audit_events_no_delete ON audit_events;
CREATE TRIGGER audit_events_no_delete
BEFORE DELETE ON audit_events
FOR EACH ROW
EXECUTE FUNCTION prevent_audit_event_mutation();
