package com.vnova.core.events;

import com.vnova.core.authorization.RequestContext;
import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventNaming;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Emitted when a turn is accepted and queued for asynchronous processing.
 */
public class TurnRequestedEvent extends BaseEvent {

    private final String turnId;

    public TurnRequestedEvent(String turnId, RequestContext ctx, EventIdGenerator idGenerator, EventTimeProvider timeProvider) {
        super("TurnService", ctx.correlationId(), ctx.sessionId(), ctx.tenantId(), idGenerator, timeProvider);
        this.turnId = turnId;
    }

    @Override
    public String getEventType() {
        return EventNaming.USER_TURN_REQUESTED;
    }

    @Override
    public String getCategory() {
        return EventNaming.CATEGORY_USER;
    }

    @Override
    public boolean isPersistent() {
        return true;
    }

    public String getTurnId() {
        return turnId;
    }
}
