package com.vnova.core.memory.event;

import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventNaming;
import com.vnova.observability.event.EventTimeProvider;
import java.util.Objects;

/**
 * Unified event schema for memory operation observability.
 */
public class MemoryOperationEvent extends BaseMemoryEvent {

    private final MemoryOperationType operation;
    private final MemoryOperationOutcome outcome;
    private final Integer contextEntries;
    private final String errorType;
    private final String errorMessage;

    public MemoryOperationEvent(
            String correlationId,
            String tenantId,
            String sessionId,
            MemoryOperationType operation,
            MemoryOperationOutcome outcome,
            Integer contextEntries,
            String errorType,
            String errorMessage,
            EventIdGenerator idGenerator,
            EventTimeProvider timeProvider) {
        super(correlationId, tenantId, sessionId, idGenerator, timeProvider);
        this.operation = Objects.requireNonNull(operation, "operation must not be null");
        this.outcome = Objects.requireNonNull(outcome, "outcome must not be null");
        this.contextEntries = normalizeContextEntries(contextEntries);
        this.errorType = normalize(errorType);
        this.errorMessage = normalizeErrorMessage(errorMessage);
    }

    @Override
    public String getEventType() {
        return "system.memory.operation";
    }

    @Override
    public boolean isPersistent() {
        return false; // Metrics only by default
    }

    public MemoryOperationType getOperation() {
        return operation;
    }

    public MemoryOperationOutcome getOutcome() {
        return outcome;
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
        if (normalized.length() <= 256) {
            return normalized;
        }
        return normalized.substring(0, 256);
    }
}
