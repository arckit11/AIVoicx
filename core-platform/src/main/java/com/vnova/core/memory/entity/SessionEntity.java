package com.vnova.core.memory.entity;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a session.
 * Will be mapped to the "sessions" table when R2DBC is introduced.
 */
public class SessionEntity {

    private String sessionId;
    private String tenantId;
    private String userId;
    private Instant startedAt;
    private Instant lastActiveAt;

    public void init() {
        if (sessionId == null)
            sessionId = UUID.randomUUID().toString();
        if (startedAt == null)
            startedAt = Instant.now();
        lastActiveAt = Instant.now();
    }

    // ── Getters & Setters ──
    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getLastActiveAt() {
        return lastActiveAt;
    }

    public void setLastActiveAt(Instant lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
    }
}
