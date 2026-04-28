package com.vnova.core.memory.event;

import java.time.Instant;

/**
 * Event emitted when a session is purged (all memory data deleted).
 */
public class MemoryPurgeEvent extends BaseMemoryEvent {

    private final Instant timestamp;

    public MemoryPurgeEvent(
            String correlationId,
            String tenantId,
            String sessionId,
            com.vnova.observability.event.EventIdGenerator idGenerator,
            com.vnova.observability.event.EventTimeProvider timeProvider) {
        super(correlationId, tenantId, sessionId, idGenerator, timeProvider);
        this.timestamp = Instant.now();
    }

    @Override
    public String getEventType() {
        return "MEMORY_PURGE";
    }

    public Instant getPurgeTimestamp() {
        return timestamp;
    }
}
