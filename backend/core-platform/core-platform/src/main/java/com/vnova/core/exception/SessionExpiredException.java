package com.vnova.core.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a session has expired due to inactivity.
 *
 * <p>
 * Mapped to HTTP 401 (Unauthorized) by {@link GlobalExceptionHandler} and
 * logged at {@code INFO} level — this is an expected lifecycle event, not an
 * application error.
 *
 * <p>
 * Carries {@code sessionId} and {@code tenantId} so that the exception
 * handler can emit a structured {@code SESSION_EXPIRED} event without
 * additional lookups.
 */
public class SessionExpiredException extends CoreException {

    private static final String DEFAULT_MESSAGE = "Your session has expired due to inactivity.";

    private final String sessionId;
    private final String tenantId;

    public SessionExpiredException() {
        super(ErrorCodes.SESSION_EXPIRED, DEFAULT_MESSAGE, HttpStatus.UNAUTHORIZED);
        this.sessionId = null;
        this.tenantId = null;
    }

    public SessionExpiredException(String sessionId) {
        super(ErrorCodes.SESSION_EXPIRED, DEFAULT_MESSAGE, HttpStatus.UNAUTHORIZED);
        this.sessionId = sessionId;
        this.tenantId = null;
    }

    public SessionExpiredException(String sessionId, String tenantId) {
        super(ErrorCodes.SESSION_EXPIRED, DEFAULT_MESSAGE, HttpStatus.UNAUTHORIZED);
        this.sessionId = sessionId;
        this.tenantId = tenantId;
    }

    /** Session identifier that triggered this exception, or {@code null}. */
    public String getSessionId() {
        return sessionId;
    }

    /** Tenant identifier associated with the expired session, or {@code null}. */
    public String getTenantId() {
        return tenantId;
    }
}
