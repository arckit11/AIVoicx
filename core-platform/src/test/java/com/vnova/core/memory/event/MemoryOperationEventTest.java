package com.vnova.core.memory.event;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MemoryOperationEventTest {

    @Test
    @DisplayName("constructor should reject blank correlation id")
    void constructorShouldRejectBlankCorrelationId() {
        assertThrows(IllegalArgumentException.class, () -> new MemoryOperationEvent(
                "tenant-1",
                "session-1",
                " ",
                MemoryOperationType.READ,
                MemoryOperationOutcome.SUCCESS,
                null,
                null,
                null));
    }

    @Test
    @DisplayName("constructor should clamp negative context entries")
    void constructorShouldClampNegativeContextEntries() {
        MemoryOperationEvent event = new MemoryOperationEvent(
                "tenant-1",
                "session-1",
                "corr-1",
                MemoryOperationType.READ,
                MemoryOperationOutcome.SUCCESS,
                -5,
                null,
                null);

        assertEquals(0, event.getContextEntries());
    }

    @Test
    @DisplayName("constructor should trim oversized error message")
    void constructorShouldTrimOversizedErrorMessage() {
        String oversized = "x".repeat(300);

        MemoryOperationEvent event = new MemoryOperationEvent(
                "tenant-1",
                "session-1",
                "corr-1",
                MemoryOperationType.WRITE,
                MemoryOperationOutcome.FAILURE,
                null,
                "IllegalStateException",
                oversized);

        assertEquals(256, event.getErrorMessage().length());
    }
}
