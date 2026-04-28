package com.vnova.core.memory.event;

import java.time.Instant;

/**
 * Event emitted when a new conversation turn is persisted.
 */
public class MemoryWriteEvent extends BaseMemoryEvent {

    private final String turnId;
    private final String role;
    private final Instant timestamp;

    public MemoryWriteEvent(String correlationId, String tenantId, String sessionId, String turnId, String role,
                          com.vnova.observability.event.EventIdGenerator idGenerator, com.vnova.observability.event.EventTimeProvider timeProvider) {
        super(correlationId, tenantId, sessionId, idGenerator, timeProvider);
        this.turnId = turnId;
        this.role = role;
        this.timestamp = Instant.now();
    }

    @Override
    public String getEventType() {
        return "MEMORY_WRITE";
    }

    public String getTurnId() {
        return turnId;
    }

    public String getRole() {
        return role;
    }

    public Instant getWriteTimestamp() {
        return timestamp;
    }
}
