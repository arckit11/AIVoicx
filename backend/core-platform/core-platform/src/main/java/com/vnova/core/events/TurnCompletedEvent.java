package com.vnova.core.events;

import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Emitted when a turn has been successfully processed (LLM called, action validated).
 */
public class TurnCompletedEvent extends BaseEvent {

    private static final String EVENT_TYPE = "TURN_COMPLETED";
    private static final String SOURCE = "TurnProcessingWorker";

    private final String turnId;
    private final String sessionId;
    private final String intent;
    private final String action;
    private final double confidence;

    public TurnCompletedEvent(String turnId, String sessionId, String intent, String action, double confidence) {
        super(SOURCE, new EventIdGenerator(), new EventTimeProvider());
        this.turnId = turnId;
        this.sessionId = sessionId;
        this.intent = intent;
        this.action = action;
        this.confidence = confidence;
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
