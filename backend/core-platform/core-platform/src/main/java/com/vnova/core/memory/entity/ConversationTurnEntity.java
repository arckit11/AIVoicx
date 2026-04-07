package com.vnova.core.memory.entity;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

/**
 * Represents a single conversation turn persisted in the database.
 *
 * <p>
 * Each turn captures who spoke ({@code role}), what was said ({@code content}),
 * and when it happened. The {@code turnType} field classifies the turn
 * (e.g. "message", "summary").
 * </p>
 */
@Table("conversation_turns")
public class ConversationTurnEntity {

    @Id
    @Column("id")
    private UUID id;

    @Column("tenant_id")
    private UUID tenantId;

    @Column("session_id")
    private UUID sessionId;

    @Column("role")
    private String role;

    @Column("turn_type")
    private String turnType;

    @Column("content")
    private String content;

    @Column("metadata")
    private String metadata;

    @Column("created_at")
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

    public String getMetadata() {
        return metadata;
    }

    public void setMetadata(String metadata) {
        this.metadata = metadata;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
