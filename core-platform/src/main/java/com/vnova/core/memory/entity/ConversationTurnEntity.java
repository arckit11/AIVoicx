package com.vnova.core.memory.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import java.time.Instant;

@Table("conversation_turns")
public class ConversationTurnEntity {

    @Id
    @Column("turn_id")
    private String turnId;

    @Column("session_id")
    private String sessionId;

    @Column("tenant_id")
    private String tenantId;

    @Column("role")
    private String role;

    @Column("turn_type")
    private String turnType = "message";

    @Column("content")
    @javax.persistence.Convert(converter = com.vnova.core.security.EncryptedStringConverter.class)
    private String content;

    @Column("created_at")
    private Instant createdAt;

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

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getTurnType() {
        return turnType;
    }

    public void setTurnType(String turnType) {
        this.turnType = turnType;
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
