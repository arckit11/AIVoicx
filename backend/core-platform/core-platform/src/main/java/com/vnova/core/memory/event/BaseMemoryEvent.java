package com.vnova.core.memory.event;

import com.vnova.core.exception.TenantContextMissingException;
import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventNaming;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Base class for all memory-related domain events.
 */
public abstract class BaseMemoryEvent extends BaseEvent {

    protected BaseMemoryEvent(String correlationId, String tenantId, String sessionId,
                            EventIdGenerator idGenerator, EventTimeProvider timeProvider) {
        super("core-platform", correlationId, sessionId, tenantId, idGenerator, timeProvider);

        if (tenantId == null || tenantId.isBlank()) {
            throw new TenantContextMissingException("tenantId must not be null or blank");
        }
    }

    @Override
    public String getCategory() {
        return EventNaming.CATEGORY_SYSTEM;
    }
}