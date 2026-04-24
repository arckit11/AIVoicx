package com.vnova.core.events;

import com.vnova.core.authorization.RequestContext;
import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventNaming;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Emitted when a turn has been successfully processed (LLM called, action validated).
 */
public class TurnCompletedEvent extends BaseEvent {

    private final String turnId;
    private final String intent;
    private final String action;
    private final double confidence;

    public TurnCompletedEvent(String turnId, RequestContext ctx, String intent, String action, double confidence,
                            EventIdGenerator idGenerator, EventTimeProvider timeProvider) {
        super("TurnProcessingWorker", 
              ctx != null ? ctx.correlationId() : "unknown", 
              ctx != null ? ctx.sessionId() : "unknown", 
              ctx != null ? ctx.tenantId() : "unknown", 
              idGenerator, 
              timeProvider);
        this.turnId = turnId;
        this.intent = intent;
        this.action = action;
        this.confidence = confidence;
    }

    @Override
    public String getEventType() {
        return EventNaming.USER_TURN_COMPLETED;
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

    public String getIntent() {
        return intent;
    }

    public String getAction() {
        return action;
    }

    public double getConfidence() {
        return confidence;
    }
}
