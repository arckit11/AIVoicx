package com.vnova.core.domain;

import java.time.Instant;

/**
 * Pure domain model for a user session (no JPA annotations).
 */
public class Session {

    private String sessionId;
    private String tenantId;
    private String userId;
    private Instant startedAt;
    private Instant lastActiveAt;

    public Session() {}

    public Session(String sessionId, String tenantId, String userId) {
        this.sessionId = sessionId;
        this.tenantId = tenantId;
        this.userId = userId;
        this.startedAt = Instant.now();
        this.lastActiveAt = Instant.now();
    }

    // ── Getters & Setters ──

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public Instant getLastActiveAt() { return lastActiveAt; }
    public void setLastActiveAt(Instant lastActiveAt) { this.lastActiveAt = lastActiveAt; }

    public void touch() {
        this.lastActiveAt = Instant.now();
    }
}
