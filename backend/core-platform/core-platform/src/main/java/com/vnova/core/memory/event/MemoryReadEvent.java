package com.vnova.core.memory.event;

import java.time.Instant;

/**
 * Event emitted when a memory snapshot is read for a session.
 */
public class MemoryReadEvent extends BaseMemoryEvent {

    private final String snapshotId;
    private final Instant timestamp;

    public MemoryReadEvent(String correlationId, String tenantId, String sessionId, String snapshotId,
                         com.vnova.observability.event.EventIdGenerator idGenerator, com.vnova.observability.event.EventTimeProvider timeProvider) {
        super(correlationId, tenantId, sessionId, idGenerator, timeProvider);
        this.snapshotId = snapshotId;
        this.timestamp = Instant.now();
    }

    @Override
    public String getEventType() {
        return "MEMORY_READ";
    }

    public String getSnapshotId() {
        return snapshotId;
    }

    public Instant getReadTimestamp() {
        return timestamp;
    }
}
