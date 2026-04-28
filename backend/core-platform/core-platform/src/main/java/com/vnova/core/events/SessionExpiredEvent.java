package com.vnova.core.events;

import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventNaming;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Emitted when a session has expired due to inactivity.
 */
public class SessionExpiredEvent extends BaseEvent {

    public SessionExpiredEvent(String sessionId, String tenantId, String correlationId,
                             EventIdGenerator idGenerator, EventTimeProvider timeProvider) {
        super("SessionMemoryService", correlationId, sessionId, tenantId, idGenerator, timeProvider);
    }

    @Override
    public String getEventType() {
        return EventNaming.USER_SESSION_EXPIRED;
    }

    @Override
    public String getCategory() {
        return EventNaming.CATEGORY_USER;
    }

    @Override
    public boolean isPersistent() {
        return true;
    }
}