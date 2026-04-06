package com.vnova.core.memory.record.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for rollback operations.
 */
public record RollbackMemoryRecordRequest(
        @NotNull(message = "targetVersion is required") @Min(value = 1, message = "targetVersion must be >= 1") Long targetVersion,
        String rolledBackBy) {
}
