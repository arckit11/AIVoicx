package com.vnova.observability.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Base class for all domain events in the VNova platform.
 *
 * <p>
 * Every event carries a unique ID, a source identifier, and a timestamp.
 * Subclasses must define their own {@link #getEventType()} to classify
 * the event for routing, logging, and metrics.
 * </p>
 */
public abstract class BaseEvent {

    private final String eventId;
    private final String source;
    private final Instant timestamp;

    protected BaseEvent(String source,
                    EventIdGenerator idGenerator,
                    EventTimeProvider timeProvider) {
    this.eventId = idGenerator.generate();
    this.source = source;
    this.timestamp = timeProvider.now();
}

    /**
     * Returns a string that classifies this event (e.g. "TENANT_ACCESS_VIOLATION").
     */
    public abstract String getEventType();

    public String getEventId() {
        return eventId;
    }

    public String getSource() {
        return source;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{" +
                "eventId='" + eventId + '\'' +
                ", eventType='" + getEventType() + '\'' +
                ", source='" + source + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}
