package com.vnova.core.memory.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Table("conversation_turns")
public class ConversationTurnEntity {

    @Id
    @Column("turn_id")
    private String turnId;

    @Column("session_id")
    private String sessionId;

    @Column("tenant_id")
    private String tenantId;

    @Column("turn_number")
    private int turnNumber;

    @Column("role")
    private String role;

    @Column("content")
    private String content;

    @Column("created_at")
    private Instant createdAt;

    public ConversationTurnEntity() {
    }

    public ConversationTurnEntity(String turnId, String tenantId, String sessionId, int turnNumber, String role, String content,
            Instant createdAt) {
        this.turnId = turnId;
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId cannot be null");
        this.sessionId = sessionId;
        this.turnNumber = turnNumber;
        this.role = role;
        this.content = content;
        this.createdAt = createdAt;
    }

    public void prePersist() {
        if (turnId == null || turnId.isBlank()) {
            turnId = UUID.randomUUID().toString();
        }
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalStateException("tenantId cannot be null or blank");
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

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

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalArgumentException("tenantId cannot be null or blank");
        }
        this.tenantId = tenantId;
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
