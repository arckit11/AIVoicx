package com.vnova.core.decision.intent.event;

import com.vnova.core.exception.TenantContextMissingException;
import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Base class for decision-layer intent events.
 *
 * <p>Enforces tenantId and sessionId presence so events are always attributable for auditing.</p>
 */
public abstract class BaseIntentEvent extends BaseEvent {

    private final String tenantId;
    private final String sessionId;

    protected BaseIntentEvent(String tenantId, String sessionId) {
        super("core-platform", new EventIdGenerator(), new EventTimeProvider());
        if (tenantId == null || tenantId.isBlank()) {
            throw new TenantContextMissingException("tenantId must not be null or blank for intent events");
        }
        if (sessionId == null || sessionId.isBlank()) {
            throw new TenantContextMissingException("sessionId must not be null or blank for intent events");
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

