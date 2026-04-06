-- =============================================================================
-- create_tables.sql
-- Baseline schema for the Memory & Context module (multi-tenant AI commerce)
-- =============================================================================

-- ============================================================================
-- TENANTS — root of the multi-tenant hierarchy
-- ============================================================================
CREATE TABLE tenants (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(255) NOT NULL,
    slug        VARCHAR(100) NOT NULL UNIQUE,
    plan        VARCHAR(50)  NOT NULL DEFAULT 'free',
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_tenants_slug ON tenants (slug);

-- ============================================================================
-- USERS — belongs to a tenant
-- ============================================================================
CREATE TABLE users (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id    UUID         NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    external_id  VARCHAR(255) NOT NULL,
    display_name VARCHAR(255),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),

    UNIQUE (tenant_id, external_id)
);

CREATE INDEX idx_users_tenant ON users (tenant_id);

-- ============================================================================
-- SESSIONS — metadata only (live state is in Redis)
-- ============================================================================
CREATE TABLE sessions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id       UUID        NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id         UUID        NOT NULL REFERENCES users(id)   ON DELETE CASCADE,
    started_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_active_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    ended_at        TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_sessions_tenant      ON sessions (tenant_id);
CREATE INDEX idx_sessions_user        ON sessions (user_id);
CREATE INDEX idx_sessions_last_active ON sessions (last_active_at);

-- ============================================================================
-- CONVERSATION_TURNS — append-only log of user/assistant exchanges
-- ============================================================================
CREATE TABLE conversation_turns (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id   UUID        NOT NULL REFERENCES tenants(id)  ON DELETE CASCADE,
    session_id  UUID        NOT NULL REFERENCES sessions(id) ON DELETE CASCADE,
    role        VARCHAR(32) NOT NULL,
    turn_type   VARCHAR(32) NOT NULL DEFAULT 'message',
    content     TEXT        NOT NULL,
    metadata    JSONB,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_conv_turns_tenant_session ON conversation_turns (tenant_id, session_id);
CREATE INDEX idx_conv_turns_created        ON conversation_turns (created_at);

-- ============================================================================
-- USER_MEMORY — long-term, user-level preferences and derived signals
-- ============================================================================
CREATE TABLE user_memory (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id   UUID        NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id     UUID        NOT NULL REFERENCES users(id)   ON DELETE CASCADE,
    memory_type VARCHAR(64) NOT NULL DEFAULT 'preferences',
    memory_data JSONB       NOT NULL DEFAULT '{}',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),

    UNIQUE (tenant_id, user_id, memory_type)
);

CREATE INDEX idx_user_memory_tenant_user ON user_memory (tenant_id, user_id);

-- ============================================================================
-- MEMORY_SNAPSHOTS — point-in-time context snapshots for a session
-- ============================================================================
CREATE TABLE memory_snapshots (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id   UUID        NOT NULL REFERENCES tenants(id)  ON DELETE CASCADE,
    session_id  UUID        NOT NULL REFERENCES sessions(id) ON DELETE CASCADE,
    context     JSONB       NOT NULL DEFAULT '{}',
    token_count INTEGER,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_snapshots_tenant_session ON memory_snapshots (tenant_id, session_id);
CREATE INDEX idx_snapshots_created        ON memory_snapshots (created_at);

-- ============================================================================
-- SUMMARIES — pruned/summarized context stored long-term
-- ============================================================================
CREATE TABLE summaries (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id   UUID        NOT NULL REFERENCES tenants(id)  ON DELETE CASCADE,
    session_id  UUID        NOT NULL REFERENCES sessions(id) ON DELETE CASCADE,
    summary     TEXT        NOT NULL,
    token_count INTEGER,
    source_type VARCHAR(32) NOT NULL DEFAULT 'pruning',
    metadata    JSONB,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_summaries_tenant_session ON summaries (tenant_id, session_id);
CREATE INDEX idx_summaries_created        ON summaries (created_at);

-- =============================================================================
-- MODEL_ROUTING_LOGS — logs each LLM routing decision for traceability
-- =============================================================================
CREATE TABLE model_routing_logs (
    id SERIAL PRIMARY KEY,
    tenant_id UUID REFERENCES tenants(id),
    timestamp TIMESTAMPTZ NOT NULL DEFAULT now(),
    request_id VARCHAR(255) NOT NULL,
    model_name VARCHAR(100) NOT NULL,
    routing_reason VARCHAR(255),
    input_type VARCHAR(50),
    user_id UUID
);

-- Optional: enable row-level security
ALTER TABLE model_routing_logs ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_routing_logs
    ON model_routing_logs FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::UUID);

-- =============================================================================
-- EXECUTION_TRACES — aggregated execution traces for replay and debugging
-- =============================================================================
CREATE TABLE execution_traces (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    execution_id    VARCHAR(255) NOT NULL UNIQUE,
    session_id      VARCHAR(255) NOT NULL,
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    total_steps     INTEGER DEFAULT 0,
    completed_steps INTEGER DEFAULT 0,
    failed_steps    INTEGER DEFAULT 0,
    status          VARCHAR(32) NOT NULL DEFAULT 'RECORDING', -- RECORDING, COMPLETED, REPLAYED
    started_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at    TIMESTAMPTZ,
    replayed_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_execution_traces_execution_id ON execution_traces (execution_id);
CREATE INDEX idx_execution_traces_session_id   ON execution_traces (session_id);
CREATE INDEX idx_execution_traces_tenant_user  ON execution_traces (tenant_id, user_id);
CREATE INDEX idx_execution_traces_status       ON execution_traces (status);
CREATE INDEX idx_execution_traces_started_at   ON execution_traces (started_at);
CREATE INDEX idx_execution_traces_replayed_at  ON execution_traces (replayed_at);
-- =============================================================================
-- EXECUTION_STEP_LOGS - step-by-step execution details for replay/debugging
-- =============================================================================
CREATE TABLE execution_step_logs (
    id             VARCHAR(64) PRIMARY KEY,
    execution_id   VARCHAR(255) NOT NULL,
    step_number    INTEGER NOT NULL,
    step_name      VARCHAR(255) NOT NULL,
    timestamp      TIMESTAMPTZ NOT NULL DEFAULT now(),
    status         VARCHAR(32) NOT NULL,
    input_payload  TEXT,
    output_payload TEXT,
    error_message  TEXT,
    session_id     VARCHAR(255),
    agent_id       VARCHAR(255)
);

CREATE INDEX idx_execution_step_logs_execution_id ON execution_step_logs (execution_id);
CREATE INDEX idx_execution_step_logs_step_number  ON execution_step_logs (execution_id, step_number);
CREATE INDEX idx_execution_step_logs_session_id   ON execution_step_logs (session_id);
