package com.vnova.core.memory.event;

/**
 * Supported memory operations emitted through observability events.
 */
public enum MemoryOperationType {
    READ("read"),
    WRITE("write"),
    UPDATE_CONTEXT("update_context"),
    CLEAR_CONTEXT("clear_context"),
    PURGE("purge");

    private final String metricTagValue;

    MemoryOperationType(String metricTagValue) {
        this.metricTagValue = metricTagValue;
    }

    public String metricTagValue() {
        return metricTagValue;
    }
}
