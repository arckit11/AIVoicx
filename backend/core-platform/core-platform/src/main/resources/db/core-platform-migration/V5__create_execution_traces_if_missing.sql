CREATE TABLE IF NOT EXISTS execution_traces (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    execution_id    VARCHAR(255) NOT NULL UNIQUE,
    session_id      VARCHAR(255) NOT NULL,
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    total_steps     INTEGER DEFAULT 0,
    completed_steps INTEGER DEFAULT 0,
    failed_steps    INTEGER DEFAULT 0,
    status          VARCHAR(32) NOT NULL DEFAULT 'RECORDING',
    started_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at    TIMESTAMPTZ,
    replayed_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_execution_traces_execution_id ON execution_traces (execution_id);
CREATE INDEX IF NOT EXISTS idx_execution_traces_session_id ON execution_traces (session_id);
CREATE INDEX IF NOT EXISTS idx_execution_traces_tenant_user ON execution_traces (tenant_id, user_id);
CREATE INDEX IF NOT EXISTS idx_execution_traces_status ON execution_traces (status);
CREATE INDEX IF NOT EXISTS idx_execution_traces_started_at ON execution_traces (started_at);
CREATE INDEX IF NOT EXISTS idx_execution_traces_replayed_at ON execution_traces (replayed_at);
