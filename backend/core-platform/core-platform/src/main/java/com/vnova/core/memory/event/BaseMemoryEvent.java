package com.vnova.core.memory.event;

import com.vnova.core.exception.TenantContextMissingException;
import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Base class for all memory-related domain events.
 * Enforces tenantId and sessionId presence — no event can be created without
 * valid, non-blank values for both.
 */
public abstract class BaseMemoryEvent extends BaseEvent {

    private final String tenantId;
    private final String sessionId;

    protected BaseMemoryEvent(String tenantId, String sessionId) {
        super("core-platform", new EventIdGenerator(), new EventTimeProvider());

        // Strict enforcement — blank or null tenantId is a system-level invariant
        // violation
        if (tenantId == null || tenantId.isBlank()) {
            throw new TenantContextMissingException(
                    "tenantId must not be null or blank for memory events");
        }
        if (sessionId == null || sessionId.isBlank()) {
            throw new TenantContextMissingException(
                    "sessionId must not be null or blank for memory events");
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