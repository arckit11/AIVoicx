-- V2__add_tenant_id_to_memory_snapshots.sql

ALTER TABLE memory_snapshots
    ADD COLUMN tenant_id VARCHAR(100) NOT NULL;

CREATE INDEX idx_memory_tenant_session
    ON memory_snapshots (tenant_id, session_id);

