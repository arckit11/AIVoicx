CREATE TABLE IF NOT EXISTS execution_step_logs (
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

CREATE INDEX IF NOT EXISTS idx_execution_step_logs_execution_id ON execution_step_logs (execution_id);
CREATE INDEX IF NOT EXISTS idx_execution_step_logs_step_number ON execution_step_logs (execution_id, step_number);
CREATE INDEX IF NOT EXISTS idx_execution_step_logs_session_id ON execution_step_logs (session_id);
