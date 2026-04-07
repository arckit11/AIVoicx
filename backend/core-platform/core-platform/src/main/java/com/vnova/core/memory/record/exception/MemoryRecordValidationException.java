package com.vnova.core.memory.record.exception;

import com.vnova.core.exception.CoreException;
import org.springframework.http.HttpStatus;

/**
 * Raised when incoming memory requests fail deterministic validation rules.
 */
public class MemoryRecordValidationException extends CoreException {

    public MemoryRecordValidationException(String message) {
        super("MEMORY_VALIDATION_FAILED", message, HttpStatus.BAD_REQUEST);
    }
}
