package com.vnova.core.events;

import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Emitted when a turn is accepted and queued for asynchronous processing.
 */
public class TurnRequestedEvent extends BaseEvent {

    private static final String EVENT_TYPE = "TURN_REQUESTED";
    private static final String SOURCE = "TurnService";

    private final String turnId;
    private final String sessionId;
    private final String correlationId;

    public TurnRequestedEvent(String turnId, String sessionId, String correlationId) {
        super(SOURCE, new EventIdGenerator(), new EventTimeProvider());
        this.turnId = turnId;
        this.sessionId = sessionId;
        this.correlationId = correlationId;
    }

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }

    public String getTurnId() {
        return turnId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getCorrelationId() {
        return correlationId;
    }
}
