package com.vnova.core.memory.entity;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a memory snapshot.
 * Will be mapped to the "memory_snapshots" table when R2DBC is introduced.
 */
public class MemorySnapshotEntity {

    private String snapshotId;
    private String sessionId;
    private String contextJson;
    private Instant createdAt;

    public void init() {
        if (snapshotId == null)
            snapshotId = UUID.randomUUID().toString();
        if (createdAt == null)
            createdAt = Instant.now();
    }

    // ── Getters & Setters ──
    public String getSnapshotId() {
        return snapshotId;
    }

    public void setSnapshotId(String snapshotId) {
        this.snapshotId = snapshotId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getContextJson() {
        return contextJson;
    }

    public void setContextJson(String contextJson) {
        this.contextJson = contextJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
