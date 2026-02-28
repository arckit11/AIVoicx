package com.vnova.core.memory.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import java.time.Instant;

@Table("memory_snapshots")
public class MemorySnapshotEntity {

    @Id
    @Column("snapshot_id")
    private String snapshotId;

    @Column("tenant_id")
    private String tenantId;

    @Column("session_id")
    private String sessionId;

    @Column("context_json")
    @javax.persistence.Convert(converter = com.vnova.core.security.EncryptedStringConverter.class)
    private String contextJson;

    @Column("created_at")
    private Instant createdAt;

    // ── Getters & Setters ──
    public String getSnapshotId() {
        return snapshotId;
    }

    public void setSnapshotId(String snapshotId) {
        this.snapshotId = snapshotId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getContextJson() {
        return contextJson;
    }

    public void setContextJson(String contextJson) {
        this.contextJson = contextJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
