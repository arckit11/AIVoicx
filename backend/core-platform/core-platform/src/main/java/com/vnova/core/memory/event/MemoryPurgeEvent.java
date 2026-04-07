package com.vnova.core.memory.event;

import java.time.Instant;

/**
 * Event emitted when a session is purged (all memory data deleted).
 */
public class MemoryPurgeEvent extends BaseMemoryEvent {

    private final Instant timestamp;

    public MemoryPurgeEvent(String tenantId, String sessionId) {
        super(tenantId, sessionId);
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
