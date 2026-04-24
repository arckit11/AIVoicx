package com.vnova.core.events;

import com.vnova.core.authorization.RequestContext;
import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventNaming;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Emitted when a turn processing fails (LLM error, action validation failure, etc).
 */
public class TurnFailedEvent extends BaseEvent {

    private final String turnId;
    private final String failureReason;
    private final String errorMessage;

    public TurnFailedEvent(String turnId, RequestContext ctx, String failureReason, String errorMessage,
                         EventIdGenerator idGenerator, EventTimeProvider timeProvider) {
        super("TurnProcessingWorker", 
              ctx != null ? ctx.correlationId() : "unknown", 
              ctx != null ? ctx.sessionId() : "unknown", 
              ctx != null ? ctx.tenantId() : "unknown", 
              idGenerator, 
              timeProvider);
        this.turnId = turnId;
        this.failureReason = failureReason;
        this.errorMessage = errorMessage;
    }

    @Override
    public String getEventType() {
        return EventNaming.USER_TURN_FAILED;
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

    public String getFailureReason() {
        return failureReason;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
