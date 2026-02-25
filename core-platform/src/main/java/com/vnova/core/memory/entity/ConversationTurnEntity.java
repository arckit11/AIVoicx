package com.vnova.core.memory.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "conversation_turns", indexes = {
        @Index(name = "idx_ct_session_id", columnList = "session_id")
})
public class ConversationTurnEntity {

    @Id
    @Column(name = "turn_id")
    private String turnId;

    @Column(name = "session_id", nullable = false)
    private String sessionId;

    @Column(name = "turn_number", nullable = false)
    private int turnNumber;

    @Column(name = "role", nullable = false)
    private String role;

    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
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

    public int getTurnNumber() {
        return turnNumber;
    }

    public void setTurnNumber(int turnNumber) {
        this.turnNumber = turnNumber;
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
