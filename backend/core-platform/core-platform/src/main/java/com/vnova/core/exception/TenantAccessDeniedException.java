package com.vnova.core.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a tenant attempts to access a session that belongs to another
 * tenant.
 *
 * <p>
 * Mapped to HTTP 403 (Forbidden) by {@link GlobalExceptionHandler}.
 */
public class TenantAccessDeniedException extends CoreException {

    private static final String DEFAULT_MESSAGE = "Access to session denied: Tenant mismatch.";

    private final String sessionId;
    private final String requestTenantId;
    private final String sessionTenantId;

    public TenantAccessDeniedException(String sessionId, String requestTenantId, String sessionTenantId) {
        super(ErrorCodes.TENANT_ACCESS_DENIED, DEFAULT_MESSAGE, HttpStatus.FORBIDDEN);
        this.sessionId = sessionId;
        this.requestTenantId = requestTenantId;
        this.sessionTenantId = sessionTenantId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getRequestTenantId() {
        return requestTenantId;
    }

    public String getSessionTenantId() {
        return sessionTenantId;
    }
}
