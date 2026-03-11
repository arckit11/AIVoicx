package com.vnova.core.memory.entity;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a single conversation turn persisted in the database.
 *
 * <p>
 * Each turn captures who spoke ({@code role}), what was said ({@code content}),
 * and when it happened. The {@code turnType} field classifies the turn
 * (e.g. "message", "summary").
 * </p>
 */
public class ConversationTurnEntity {

    private UUID id;
    private UUID tenantId;
    private UUID sessionId;
    private String role;
    private String turnType;
    private String content;
    private Instant createdAt;

    public ConversationTurnEntity() {
    }

    // ── getters & setters ────────────────────────────────────────

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public void setTenantId(UUID tenantId) {
        this.tenantId = tenantId;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public void setSessionId(UUID sessionId) {
        this.sessionId = sessionId;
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
