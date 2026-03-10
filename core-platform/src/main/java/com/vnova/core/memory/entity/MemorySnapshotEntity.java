package com.vnova.core.memory.entity;

import java.time.Instant;

/**
 * Entity representing a persisted memory snapshot in the database.
 *
 * <p>
 * Stores a serialized JSON snapshot of session memory state, scoped
 * to a tenant and session.
 * </p>
 */
public class MemorySnapshotEntity {

    private String snapshotId;
    private String tenantId;
    private String sessionId;
    private String data;
    private Instant createdAt;

    public MemorySnapshotEntity() {
    }

    // ── getters & setters ────────────────────────────────────────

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

    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = data;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
