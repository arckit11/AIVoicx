package com.vnova.core.memory.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import java.time.Instant;

/**
 * Entity for storing long-term, user-level memory context.
 * This memory persists independently of session lifecycles.
 */
@Table("user_memory")
public class UserMemoryEntity {

    @Id
    @Column("user_id")
    private String userId;

    @Column("memory_json")
    private String memoryJson;

    @Column("updated_at")
    private Instant updatedAt;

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
