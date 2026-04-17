package com.vnova.core.turn.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import com.vnova.core.turn.dto.InputType;

import io.r2dbc.postgresql.codec.Json;

/**
 * Persistence entity mapping to the 'conversation_turns' table.
 */
@Table("conversation_turns")
public class TurnEntity implements Persistable<UUID> {

    @Id
    @Column("id")
    private UUID id;

    @Column("tenant_id")
    private UUID tenantId;

    @Column("session_id")
    private UUID sessionId;

    @Column("turn_number")
    private Integer turnNumber;

    @Column("turn_id")
    private String turnIdValue;

    @Transient
    private UUID correlationId;

    @Column("turn_type")
    private InputType inputType;

    @Column("content")
    private String inputContent;

    @Column("role")
    private String role;

    @Column("metadata")
    private Json metadata;

    @Column("created_at")
    private OffsetDateTime createdAt;

    @Transient
    private String responseText;

    @Transient
    private String responseAudioPath;

    @Transient
    private OffsetDateTime responseGeneratedAt;

    @Transient
    private boolean isNew;

    public TurnEntity() {}

    public TurnEntity(UUID turnId, UUID sessionId, UUID correlationId, InputType inputType, String inputContent, Json metadata, OffsetDateTime createdAt) {
        this.id = turnId;
        this.turnIdValue = turnId != null ? turnId.toString() : null;
        this.sessionId = sessionId;
        this.correlationId = correlationId;
        this.inputType = inputType;
        this.inputContent = inputContent;
        this.metadata = metadata;
        this.createdAt = createdAt;
    }

    public static TurnEntity create(UUID turnId, UUID sessionId, UUID correlationId, InputType inputType, String inputContent, Json metadata, OffsetDateTime createdAt) {
        TurnEntity entity = new TurnEntity(turnId, sessionId, correlationId, inputType, inputContent, metadata, createdAt);
        entity.isNew = true;
        return entity;
    }

    public UUID getTurnId() {
        return id;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public void setTurnId(UUID turnId) {
        this.id = turnId;
        this.turnIdValue = turnId != null ? turnId.toString() : null;
    }

    public String getTurnIdValue() {
        return turnIdValue;
    }

    public void setTurnIdValue(String turnIdValue) {
        this.turnIdValue = turnIdValue;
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

    public UUID getCorrelationId() {
        return correlationId;
    }

    public Integer getTurnNumber() {
        return turnNumber;
    }

    public void setTurnNumber(Integer turnNumber) {
        this.turnNumber = turnNumber;
    }

    public void setCorrelationId(UUID correlationId) {
        this.correlationId = correlationId;
    }

    public InputType getInputType() {
        return inputType;
    }

    public void setInputType(InputType inputType) {
        this.inputType = inputType;
    }

    public String getInputContent() {
        return inputContent;
    }

    public void setInputContent(String inputContent) {
        this.inputContent = inputContent;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Json getMetadata() {
        return metadata;
    }

    public void setMetadata(Json metadata) {
        this.metadata = metadata;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getResponseText() {
        return responseText;
    }

    public void setResponseText(String responseText) {
        this.responseText = responseText;
    }

    public String getResponseAudioPath() {
        return responseAudioPath;
    }

    public void setResponseAudioPath(String responseAudioPath) {
        this.responseAudioPath = responseAudioPath;
    }

    public OffsetDateTime getResponseGeneratedAt() {
        return responseGeneratedAt;
    }

    public void setResponseGeneratedAt(OffsetDateTime responseGeneratedAt) {
        this.responseGeneratedAt = responseGeneratedAt;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }
}
