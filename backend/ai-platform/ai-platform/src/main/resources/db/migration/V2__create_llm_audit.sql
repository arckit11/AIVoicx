CREATE TABLE llm_audit (
    audit_id UUID PRIMARY KEY,
    tenant_id VARCHAR(100) NOT NULL,
    session_id VARCHAR(100) NOT NULL,
    request_id VARCHAR(100) NOT NULL,
    provider VARCHAR(50) NOT NULL,
    model VARCHAR(100) NOT NULL,
    use_case VARCHAR(100) NOT NULL,
    endpoint VARCHAR(150) NOT NULL,
    status VARCHAR(50) NOT NULL,
    blocked BOOLEAN NOT NULL,
    sanitization_action VARCHAR(20) NOT NULL,
    sanitization_rules VARCHAR(500) NOT NULL,
    sanitized_prompt TEXT NULL,
    prompt_hash VARCHAR(64) NULL,
    token_usage_reference VARCHAR(100) NULL,
    error_type VARCHAR(100) NULL,
    error_message VARCHAR(500) NULL,
    event_timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    schema_version VARCHAR(10) NOT NULL
);

CREATE INDEX idx_llm_audit_tenant_time ON llm_audit (tenant_id, event_timestamp);
CREATE INDEX idx_llm_audit_request_id ON llm_audit (request_id);
CREATE INDEX idx_llm_audit_session_id ON llm_audit (session_id);
CREATE INDEX idx_llm_audit_provider_model ON llm_audit (provider, model);
