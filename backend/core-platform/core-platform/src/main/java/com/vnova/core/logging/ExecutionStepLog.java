package com.vnova.core.logging;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "execution_step_logs")
public class ExecutionStepLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String executionId;

    @Column(nullable = false)
    private int stepNumber;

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
    private String errorMessage;

    @Column
private String sessionId;

@Column
private String agentId;

    public ExecutionStepLog() {
    }

    public ExecutionStepLog(
        String executionId,
        String sessionId,
        String agentId,
        int stepNumber,
        String stepName,
        String status,
        String inputPayload,
        String outputPayload,
        String errorMessage) {

    this.executionId = executionId;
    this.sessionId = sessionId;
    this.agentId = agentId;
    this.stepNumber = stepNumber;
    this.stepName = stepName;
    this.timestamp = Instant.now(); // ✅ keep your design
    this.status = status;
    this.inputPayload = inputPayload;
    this.outputPayload = outputPayload;
    this.errorMessage = errorMessage;
}

    public String getId() {
        return id;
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

    public void setExecutionId(String executionId) {
        this.executionId = executionId;
    }

    public void setStepNumber(int stepNumber) {
        this.stepNumber = stepNumber;
    }

    public void setStepName(String stepName) {
        this.stepName = stepName;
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
}