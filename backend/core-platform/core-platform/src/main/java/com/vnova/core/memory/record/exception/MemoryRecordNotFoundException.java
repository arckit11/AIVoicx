package com.vnova.core.memory.record.exception;

import com.vnova.core.exception.CoreException;
import org.springframework.http.HttpStatus;

/**
 * Raised when a memory record cannot be located.
 */
public class MemoryRecordNotFoundException extends CoreException {

    public MemoryRecordNotFoundException(String namespace, String key, Long version) {
        super("MEMORY_NOT_FOUND", buildMessage(namespace, key, version), HttpStatus.NOT_FOUND);
    }

    private static String buildMessage(String namespace, String key, Long version) {
        if (version == null) {
            return "No active memory record found for namespace='" + namespace + "' key='" + key + "'";
        }
        return "No memory record found for namespace='" + namespace + "' key='" + key + "' version=" + version;
    }
}
