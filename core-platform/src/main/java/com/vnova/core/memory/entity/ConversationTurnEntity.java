package com.vnova.core.memory.entity;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a single conversation turn.
 * Will be mapped to the "conversation_turns" table when R2DBC is introduced.
 */
public class ConversationTurnEntity {

    private String turnId;
    private String sessionId;
    private String role;
    private String content;
    private Instant createdAt;

    public void init() {
        if (turnId == null)
            turnId = UUID.randomUUID().toString();
        if (createdAt == null)
            createdAt = Instant.now();
    }

    // ── Getters & Setters ──
    public String getTurnId() {
        return turnId;
    }

    public void setTurnId(String turnId) {
        this.turnId = turnId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
