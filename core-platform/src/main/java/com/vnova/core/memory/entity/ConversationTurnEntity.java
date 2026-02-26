package com.vnova.core.memory.entity;

import java.time.Instant;

<<<<<<< HEAD
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("conversation_turns")
=======
@Entity
@Table(name = "conversation_turns", indexes = {
        @Index(name = "idx_ct_session_id", columnList = "session_id")
})
>>>>>>> origin/main
public class ConversationTurnEntity {

    @Id
    @Column("turn_id")
    private String turnId;

    @Column("session_id")
    private String sessionId;

<<<<<<< HEAD
    @Column("role")
=======
    @Column(name = "turn_number", nullable = false)
    private int turnNumber;

    @Column(name = "role", nullable = false)
>>>>>>> origin/main
    private String role;

    @Column("content")
    private String content;

    @Column("created_at")
    private Instant createdAt;

<<<<<<< HEAD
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

=======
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

>>>>>>> origin/main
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
