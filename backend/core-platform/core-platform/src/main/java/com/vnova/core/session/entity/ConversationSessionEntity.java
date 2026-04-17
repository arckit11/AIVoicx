package com.vnova.core.session.entity;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import io.r2dbc.postgresql.codec.Json;

/**
 * R2DBC entity mapped to the {@code conversation_sessions} table.
 *
 * <p>Represents a single multi-turn conversation session within a tenant.
 * Each session tracks its channel (voice/text), status, and arbitrary
 * metadata as a JSON string persisted to a JSONB column.</p>
 */
@Table("conversation_sessions")
public class ConversationSessionEntity implements Persistable<UUID> {

    @Id
    @Column("session_id")
    private UUID sessionId;

    @Column("tenant_id")
    private UUID tenantId;

    @Column("user_id")
    private String userId;

    @Column("channel")
    private String channel;

    @Column("status")
    private String status;

    @Column("correlation_id")
    private UUID correlationId;

    @Column("metadata")
    private Json metadata;

    @Column("closed_at")
    private Instant closedAt;

    @Column("close_reason")
    private String closeReason;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    @Transient
    private boolean isNew;

    public ConversationSessionEntity() {
    }

    // ── Builder-style factory ────────────────────────────────────────────

    public static ConversationSessionEntity create(
            UUID sessionId,
            UUID tenantId,
            String userId,
            String channel,
            String status,
            UUID correlationId,
            Json metadata
    ) {
        ConversationSessionEntity entity = new ConversationSessionEntity();
        entity.sessionId = sessionId;
        entity.tenantId = tenantId;
        entity.userId = userId;
        entity.channel = channel;
        entity.status = status;
        entity.correlationId = correlationId;
        entity.metadata = metadata;
        entity.createdAt = Instant.now();
        entity.updatedAt = Instant.now();
        entity.isNew = true;
        return entity;
    }

    // ── Getters ──────────────────────────────────────────────────────────

    public UUID getSessionId() {
        return sessionId;
    }

    @Override
    public UUID getId() {
        return sessionId;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public String getUserId() {
        return userId;
    }

    public String getChannel() {
        return channel;
    }

    public String getStatus() {
        return status;
    }

    public UUID getCorrelationId() {
        return correlationId;
    }

    public Json getMetadata() {
        return metadata;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public String getCloseReason() {
        return closeReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    // ── Setters ──────────────────────────────────────────────────────────

    public void setSessionId(UUID sessionId) {
        this.sessionId = sessionId;
    }

    public void setTenantId(UUID tenantId) {
        this.tenantId = tenantId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setCorrelationId(UUID correlationId) {
        this.correlationId = correlationId;
    }

    public void setMetadata(Json metadata) {
        this.metadata = metadata;
    }

    public void setClosedAt(Instant closedAt) {
        this.closedAt = closedAt;
    }

    public void setCloseReason(String closeReason) {
        this.closeReason = closeReason;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "ConversationSessionEntity{" +
                "sessionId=" + sessionId +
                ", tenantId=" + tenantId +
                ", userId='" + userId + '\'' +
                ", channel='" + channel + '\'' +
                ", status='" + status + '\'' +
                ", correlationId=" + correlationId +
                ", closedAt=" + closedAt +
                ", closeReason='" + closeReason + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
