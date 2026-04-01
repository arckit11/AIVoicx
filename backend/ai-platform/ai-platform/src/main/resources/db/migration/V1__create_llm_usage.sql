CREATE TABLE llm_usage (
    id UUID PRIMARY KEY,
    tenant_id VARCHAR(100) NOT NULL,
    session_id VARCHAR(100) NOT NULL,
    request_id VARCHAR(100) NOT NULL UNIQUE,
    endpoint VARCHAR(100) NOT NULL,
    use_case VARCHAR(100) NOT NULL,
    provider VARCHAR(50) NOT NULL,
    model VARCHAR(100) NOT NULL,
    prompt_tokens INT NOT NULL,
    completion_tokens INT NOT NULL,
    total_tokens INT NOT NULL,
    thoughts_tokens INT NOT NULL,
    tool_use_prompt_tokens INT NOT NULL,
    cached_content_tokens INT NOT NULL,
    estimated_cost NUMERIC(19, 8) NOT NULL,
    captured_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_llm_usage_tenant_time ON llm_usage (tenant_id, captured_at);
CREATE INDEX idx_llm_usage_model ON llm_usage (provider, model);

