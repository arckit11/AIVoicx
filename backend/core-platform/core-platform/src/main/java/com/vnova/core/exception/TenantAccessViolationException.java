package com.vnova.core.exception;

/**
 * Explicit security exception for cross-tenant access attempts.
 *
 * This exception is intentionally safe for API exposure and must be mapped to
 * HTTP 403 without leaking tenant identifiers.
 */
public class TenantAccessViolationException extends RuntimeException {

    private static final String DEFAULT_MESSAGE = "Access denied for tenant resource.";

    private final String sessionId;
    private final String requestTenantId;
    private final String resourceTenantId;

    public TenantAccessViolationException(String sessionId, String requestTenantId, String resourceTenantId) {
        super(DEFAULT_MESSAGE);
        this.sessionId = sessionId;
        this.requestTenantId = requestTenantId;
        this.resourceTenantId = resourceTenantId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getRequestTenantId() {
        return requestTenantId;
    }

    public String getResourceTenantId() {
        return resourceTenantId;
    }
}
