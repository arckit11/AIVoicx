package com.vnova.core.logging;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "audit_events")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String executionId;

    @Column(nullable = false)
    private String sessionId;

    @Column(nullable = false)
    private String agentId;

    @Column(nullable = false)
    private String stepName;

    @Column(nullable = false)
    private Instant timestamp;

    @Column(nullable = false)
    private String status;

    @Column(columnDefinition = "TEXT")
    private String inputPayload;

    @Column(columnDefinition = "TEXT")
    private String outputPayload;

    @Column(columnDefinition = "TEXT")
    private String metadata;

    public AuditEvent() {}

    public AuditEvent(
            String executionId,
            String sessionId,
            String agentId,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata
    ) {
        this.executionId = executionId;
        this.sessionId = sessionId;
        this.agentId = agentId;
        this.stepName = stepName;
        this.timestamp = Instant.now();
        this.status = status;
        this.inputPayload = inputPayload;
        this.outputPayload = outputPayload;
        this.metadata = metadata;
    }

    // Getters

    public String getId() { return id; }
    public String getExecutionId() { return executionId; }
    public String getSessionId() { return sessionId; }
    public String getAgentId() { return agentId; }
    public String getStepName() { return stepName; }
    public Instant getTimestamp() { return timestamp; }
    public String getStatus() { return status; }
    public String getInputPayload() { return inputPayload; }
    public String getOutputPayload() { return outputPayload; }
    public String getMetadata() { return metadata; }

    // Setters

    public void setExecutionId(String executionId) { this.executionId = executionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public void setAgentId(String agentId) { this.agentId = agentId; }
    public void setStepName(String stepName) { this.stepName = stepName; }
    public void setStatus(String status) { this.status = status; }
    public void setInputPayload(String inputPayload) { this.inputPayload = inputPayload; }
    public void setOutputPayload(String outputPayload) { this.outputPayload = outputPayload; }
    public void setMetadata(String metadata) { this.metadata = metadata; }
}