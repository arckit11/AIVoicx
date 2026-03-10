package com.vnova.core.memory.entity;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a session for tracking activity and expiration.
 */
public class SessionEntity {

    private UUID id;
    private UUID tenantId;
    private Instant lastActiveAt;
    private Instant createdAt;

    public SessionEntity() {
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

    public Instant getLastActiveAt() {
        return lastActiveAt;
    }

    public void setLastActiveAt(Instant lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
