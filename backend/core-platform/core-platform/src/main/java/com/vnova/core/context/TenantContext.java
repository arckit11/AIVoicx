package com.vnova.core.context;

/**
 * Immutable class representing the current tenant and session context.
 */
public final class TenantContext {

    private final String tenantId;
    private final String sessionId;

    public TenantContext(String tenantId, String sessionId) {
        if (tenantId == null || tenantId.trim().isEmpty()) {
            throw new IllegalArgumentException("tenantId cannot be null or blank");
        }
        if (sessionId == null || sessionId.trim().isEmpty()) {
            throw new IllegalArgumentException("sessionId cannot be null or blank");
        }
        this.tenantId = tenantId;
        this.sessionId = sessionId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getSessionId() {
        return sessionId;
    }
}
