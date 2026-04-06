package com.vnova.core.events;

import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Emitted when a session has expired due to inactivity.
 *
 * <p>
 * Carries session, tenant, and optional correlation identifiers
 * for structured audit logging and future message-broker integration.
 */
public class SessionExpiredEvent extends BaseEvent {

    private static final String EVENT_TYPE = "SESSION_EXPIRED";
    private static final String SOURCE = "SessionMemoryService";

    private final String sessionId;
    private final String tenantId;
    private final String correlationId;

    public SessionExpiredEvent(String sessionId, String tenantId, String correlationId) {
        super(SOURCE,
              new EventIdGenerator(),
              new EventTimeProvider());
        this.sessionId = sessionId;
        this.tenantId = tenantId;
        this.correlationId = correlationId;
    }

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getCorrelationId() {
        return correlationId;
    }
}