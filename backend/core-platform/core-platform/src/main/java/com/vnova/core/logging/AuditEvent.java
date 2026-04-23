package com.vnova.core.logging;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.PersistenceCreator;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("audit_events")
public class AuditEvent implements Persistable<String> {

    @Id
    @Column("id")
    private final String id;

    @Transient
    private final boolean newEntity;

    @Column("execution_id")
    private final String executionId;

    @Column("session_id")
    private final String sessionId;

    @Column("tenant_id")
    private final String tenantId;

    @Column("agent_id")
    private final String agentId;

    @Column("agent_version")
    private final String agentVersion;

    @Column("event_category")
    private final String eventCategory;

    @Column("event_type")
    private final String eventType;

    @Column("step_name")
    private final String stepName;

    @Column("timestamp")
    private final Instant timestamp;

    @Column("status")
    private final String status;

    @Column("input_payload")
    private final String inputPayload;

    @Column("output_payload")
    private final String outputPayload;

    @Column("metadata")
    private final String metadata;

    public AuditEvent(
            String executionId,
            String sessionId,
            String tenantId,
            String agentId,
            String agentVersion,
            String eventCategory,
            String eventType,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {
        this(
                UUID.randomUUID().toString(),
                executionId,
                sessionId,
                tenantId,
                agentId,
                agentVersion,
                eventCategory,
                eventType,
                stepName,
                Instant.now(),
                status,
                inputPayload,
                outputPayload,
                metadata,
                true);
    }

    @PersistenceCreator
    public AuditEvent(
            String id,
            String executionId,
            String sessionId,
            String tenantId,
            String agentId,
            String agentVersion,
            String eventCategory,
            String eventType,
            String stepName,
            Instant timestamp,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {
        this(
                id,
                executionId,
                sessionId,
                tenantId,
                agentId,
                agentVersion,
                eventCategory,
                eventType,
                stepName,
                timestamp,
                status,
                inputPayload,
                outputPayload,
                metadata,
                false);
    }

    private AuditEvent(
            String id,
            String executionId,
            String sessionId,
            String tenantId,
            String agentId,
            String agentVersion,
            String eventCategory,
            String eventType,
            String stepName,
            Instant timestamp,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata,
            boolean newEntity) {
        this.id = id;
        this.executionId = executionId;
        this.sessionId = sessionId;
        this.tenantId = tenantId;
        this.agentId = agentId;
        this.agentVersion = agentVersion;
        this.eventCategory = eventCategory;
        this.eventType = eventType;
        this.stepName = stepName;
        this.timestamp = timestamp;
        this.status = status;
        this.inputPayload = inputPayload;
        this.outputPayload = outputPayload;
        this.metadata = metadata;
        this.newEntity = newEntity;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    public String getExecutionId() {
        return executionId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getAgentId() {
        return agentId;
    }

    public String getAgentVersion() {
        return agentVersion;
    }

    public String getEventCategory() {
        return eventCategory;
    }

    public String getEventType() {
        return eventType;
    }

    public String getStepName() {
        return stepName;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getStatus() {
        return status;
    }

    public String getInputPayload() {
        return inputPayload;
    }

    public String getOutputPayload() {
        return outputPayload;
    }

    public String getMetadata() {
        return metadata;
    }
}
