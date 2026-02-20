package com.vnova.observability.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Base event class for all domain events.
 */
public abstract class BaseEvent {

    private final String eventId;
    private final Instant timestamp;
    private final String source;

    protected BaseEvent(String source) {
        this.eventId = UUID.randomUUID().toString();
        this.timestamp = Instant.now();
        this.source = source;
    }

    public String getEventId() {
        return eventId;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getSource() {
        return source;
    }

    /**
     * Subclasses must provide a human-readable event type name.
     */
    public abstract String getEventType();
}
