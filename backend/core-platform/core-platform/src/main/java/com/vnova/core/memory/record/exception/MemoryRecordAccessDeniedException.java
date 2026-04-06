package com.vnova.core.memory.record.exception;

import com.vnova.core.exception.CoreException;
import org.springframework.http.HttpStatus;

/**
 * Raised when the caller lacks role or namespace permission.
 */
public class MemoryRecordAccessDeniedException extends CoreException {

    public MemoryRecordAccessDeniedException(String message) {
        super("MEMORY_ACCESS_DENIED", message, HttpStatus.FORBIDDEN);
    }
}
