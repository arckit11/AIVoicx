package com.vnova.core.memory.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "memory_snapshots")
public class MemorySnapshotEntity {

    @Id
    @Column(name = "snapshot_id")
    private String snapshotId;

    @Column(name = "session_id", nullable = false)
    private String sessionId;

    @Column(name = "context_json", columnDefinition = "TEXT")
    private String contextJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (snapshotId == null) snapshotId = UUID.randomUUID().toString();
        if (createdAt == null) createdAt = Instant.now();
    }

    // ── Getters & Setters ──
    public String getSnapshotId() { return snapshotId; }
    public void setSnapshotId(String snapshotId) { this.snapshotId = snapshotId; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getContextJson() { return contextJson; }
    public void setContextJson(String contextJson) { this.contextJson = contextJson; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
