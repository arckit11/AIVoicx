package com.vnova.core.logging;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("execution_step_logs")
public class ExecutionStepLog implements Persistable<String> {

    @Id
    @Column("id")
    private String id;

    @Transient
    private boolean newEntity;

    @Column("execution_id")
    private String executionId;

    @Column("step_number")
    private int stepNumber;

    @Column("step_name")
    private String stepName;

    @Column("timestamp")
    private Instant timestamp;

    @Column("status")
    private String status;

    @Column("input_payload")
    private String inputPayload;

    @Column("output_payload")
    private String outputPayload;

    @Column("error_message")
    private String errorMessage;

    @Column("session_id")
    private String sessionId;

    @Column("agent_id")
    private String agentId;

    @Column("agent_version")
    private String agentVersion;

    public ExecutionStepLog() {
        this.newEntity = false;
    }

    public ExecutionStepLog(
            String executionId,
            String sessionId,
            String agentId,
            String agentVersion,
            int stepNumber,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String errorMessage) {
        this.id = UUID.randomUUID().toString();
        this.executionId = executionId;
        this.sessionId = sessionId;
        this.agentId = agentId;
        this.agentVersion = agentVersion;
        this.stepNumber = stepNumber;
        this.stepName = stepName;
        this.timestamp = Instant.now();
        this.status = status;
        this.inputPayload = inputPayload;
        this.outputPayload = outputPayload;
        this.errorMessage = errorMessage;
        this.newEntity = true;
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

    public int getStepNumber() {
        return stepNumber;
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

    public String getErrorMessage() {
        return errorMessage;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getAgentId() {
        return agentId;
    }

    public String getAgentVersion() {
        return agentVersion;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setExecutionId(String executionId) {
        this.executionId = executionId;
    }

    public void setStepNumber(int stepNumber) {
        this.stepNumber = stepNumber;
    }

    public void setStepName(String stepName) {
        this.stepName = stepName;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setInputPayload(String inputPayload) {
        this.inputPayload = inputPayload;
    }

    public void setOutputPayload(String outputPayload) {
        this.outputPayload = outputPayload;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public void setAgentId(String agentId) {
        this.agentId = agentId;
    }

    public void setAgentVersion(String agentVersion) {
        this.agentVersion = agentVersion;
    }

    public void markPersisted() {
        this.newEntity = false;
    }
}
