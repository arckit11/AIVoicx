package com.vnova.core.events;

import com.vnova.observability.event.BaseEvent;

/**
 * Emitted when a tenant attempts to access a session that belongs to another
 * tenant.
 *
 * <p>
 * Carries requesting tenant, session owner tenant, session ID, and correlation
 * ID for structured audit logging and potential alerting.
 */
public class TenantAccessViolationEvent extends BaseEvent {

    private static final String EVENT_TYPE = "TENANT_ACCESS_VIOLATION";
    private static final String SOURCE = "TenantSecurityScanner";

    private final String sessionId;
    private final String requestTenantId;
    private final String sessionTenantId;
    private final String correlationId;

    public TenantAccessViolationEvent(String sessionId, String requestTenantId, String sessionTenantId,
            String correlationId) {
        super(SOURCE);
        this.sessionId = sessionId;
        this.requestTenantId = requestTenantId;
        this.sessionTenantId = sessionTenantId;
        this.correlationId = correlationId;
    }

    @Override
    public String getEventType() {
        return EVENT_TYPE;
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

    public String getCorrelationId() {
        return correlationId;
    }
}
