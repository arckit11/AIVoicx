package com.vnova.core.memory.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Entity for storing long-term, user-level memory context.
 * This memory persists independently of session lifecycles.
 */
@Entity
@Table(name = "user_memory")
public class UserMemoryEntity {

    @Id
    @Column(name = "user_id")
    private String userId;

    @Column(name = "memory_json", columnDefinition = "TEXT")
    private String memoryJson;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
    }

    // ── Getters & Setters ──
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getMemoryJson() {
        return memoryJson;
    }

    public void setMemoryJson(String memoryJson) {
        this.memoryJson = memoryJson;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
