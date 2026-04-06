package com.vnova.core.memory.event;

import java.time.Instant;

/**
 * Event emitted when a memory snapshot is read for a session.
 */
public class MemoryReadEvent extends BaseMemoryEvent {

    private final String snapshotId;
    private final Instant timestamp;

    public MemoryReadEvent(String tenantId, String sessionId, String snapshotId) {
        super(tenantId, sessionId);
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
