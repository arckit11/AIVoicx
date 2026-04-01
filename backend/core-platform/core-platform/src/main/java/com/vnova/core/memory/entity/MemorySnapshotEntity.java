package com.vnova.core.memory.entity;

import java.time.Instant;
import java.util.UUID;

/**
 * Entity representing a persisted memory snapshot in the database.
 */
public class MemorySnapshotEntity {

    private UUID id;
    private UUID tenantId;
    private UUID sessionId;
    private String context;
    private int tokenCount;
    private Instant createdAt;

    public MemorySnapshotEntity() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public void setTenantId(UUID tenantId) {
        this.tenantId = tenantId;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public void setSessionId(UUID sessionId) {
        this.sessionId = sessionId;
    }

    public String getContext() {
        return context;
    }

    public void setContext(String context) {
        this.context = context;
    }

    public int getTokenCount() {
        return tokenCount;
    }

    public void setTokenCount(int tokenCount) {
        this.tokenCount = tokenCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
