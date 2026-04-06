package com.vnova.core.memory.event;

/**
 * Outcome of a memory operation event.
 */
public enum MemoryOperationOutcome {
    SUCCESS("success"),
    FAILURE("failure");

    private final String metricTagValue;

    MemoryOperationOutcome(String metricTagValue) {
        this.metricTagValue = metricTagValue;
    }

    public String metricTagValue() {
        return metricTagValue;
    }
}
