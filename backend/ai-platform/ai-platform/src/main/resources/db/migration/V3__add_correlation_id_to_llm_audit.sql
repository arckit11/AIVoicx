ALTER TABLE llm_audit
    ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(100);

CREATE INDEX IF NOT EXISTS idx_llm_audit_correlation_id ON llm_audit (correlation_id);
