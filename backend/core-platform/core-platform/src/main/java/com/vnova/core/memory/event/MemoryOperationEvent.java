package com.vnova.core.memory.event;

import java.util.Objects;

/**
 * Unified event schema for memory operation observability.
 */
public class MemoryOperationEvent extends BaseMemoryEvent {

    private static final String EVENT_TYPE = "MEMORY_OPERATION";
    private static final int MAX_ERROR_MESSAGE_LENGTH = 256;

    private final MemoryOperationType operation;
    private final MemoryOperationOutcome outcome;
    private final String correlationId;
    private final Integer contextEntries;
    private final String errorType;
    private final String errorMessage;

    public MemoryOperationEvent(
            String tenantId,
            String sessionId,
            String correlationId,
            MemoryOperationType operation,
            MemoryOperationOutcome outcome,
            Integer contextEntries,
            String errorType,
            String errorMessage) {
        super(tenantId, sessionId);
        this.operation = Objects.requireNonNull(operation, "operation must not be null");
        this.outcome = Objects.requireNonNull(outcome, "outcome must not be null");
        if (correlationId == null || correlationId.isBlank()) {
            throw new IllegalArgumentException("correlationId must not be null or blank");
        }
        this.correlationId = correlationId;
        this.contextEntries = normalizeContextEntries(contextEntries);
        this.errorType = normalize(errorType);
        this.errorMessage = normalizeErrorMessage(errorMessage);
    }

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }

    public MemoryOperationType getOperation() {
        return operation;
    }

    public MemoryOperationOutcome getOutcome() {
        return outcome;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public Integer getContextEntries() {
        return contextEntries;
    }

    public String getErrorType() {
        return errorType;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    private Integer normalizeContextEntries(Integer value) {
        if (value == null) {
            return null;
        }
        return Math.max(value, 0);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }

    private String normalizeErrorMessage(String value) {
        String normalized = normalize(value);
        if (normalized == null) {
            return null;
        }
        if (normalized.length() <= MAX_ERROR_MESSAGE_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, MAX_ERROR_MESSAGE_LENGTH);
    }
}
