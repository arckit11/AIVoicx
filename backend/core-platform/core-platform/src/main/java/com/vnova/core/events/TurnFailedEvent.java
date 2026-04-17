package com.vnova.core.events;

import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Emitted when a turn processing fails (LLM error, action validation failure, etc).
 */
public class TurnFailedEvent extends BaseEvent {

    private static final String EVENT_TYPE = "TURN_FAILED";
    private static final String SOURCE = "TurnProcessingWorker";

    private final String turnId;
    private final String sessionId;
    private final String failureReason;
    private final String errorMessage;

    public TurnFailedEvent(String turnId, String sessionId, String failureReason, String errorMessage) {
        super(SOURCE, new EventIdGenerator(), new EventTimeProvider());
        this.turnId = turnId;
        this.sessionId = sessionId;
        this.failureReason = failureReason;
        this.errorMessage = errorMessage;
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

    public String getFailureReason() {
        return failureReason;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
