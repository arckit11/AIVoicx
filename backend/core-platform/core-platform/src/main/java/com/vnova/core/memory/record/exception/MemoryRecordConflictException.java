package com.vnova.core.memory.record.exception;

import com.vnova.core.exception.CoreException;
import org.springframework.http.HttpStatus;

/**
 * Raised when optimistic locking or idempotency rules detect a conflict.
 */
public class MemoryRecordConflictException extends CoreException {

    public MemoryRecordConflictException(String message) {
        super("MEMORY_CONFLICT", message, HttpStatus.CONFLICT);
    }
}
