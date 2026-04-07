package com.vnova.core.memory.record.validation;

import com.vnova.core.memory.record.api.CreateMemoryRecordRequest;
import com.vnova.core.memory.record.api.UpdateMemoryRecordRequest;
import com.vnova.core.memory.record.config.MemoryRecordProperties;
import com.vnova.core.memory.record.exception.MemoryRecordValidationException;
import com.vnova.core.memory.record.model.MemoryNamespace;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Validation rules for memory module requests.
 */
@Component
@ConditionalOnProperty(prefix = "vnova.memory.record", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MemoryRecordRequestValidator {

    private final MemoryRecordProperties properties;

    public MemoryRecordRequestValidator(MemoryRecordProperties properties) {
        this.properties = properties;
    }

    public void validateCreate(CreateMemoryRecordRequest request, MemoryNamespace namespace) {
        if (request.value() == null || request.value().isNull()) {
            throw new MemoryRecordValidationException("value must not be null");
        }
        validateNamespace(namespace);
        validateTtl(request.ttlSeconds());
    }

    public void validateUpdate(UpdateMemoryRecordRequest request, MemoryNamespace namespace) {
        if (request.value() == null || request.value().isNull()) {
            throw new MemoryRecordValidationException("value must not be null");
        }
        if (request.expectedVersion() == null || request.expectedVersion() < 1) {
            throw new MemoryRecordValidationException("expectedVersion must be >= 1");
        }
        validateNamespace(namespace);
        validateTtl(request.ttlSeconds());
    }

    public void validatePage(int page, int size) {
        if (page < 0) {
            throw new MemoryRecordValidationException("page must be >= 0");
        }
        if (size < 1 || size > 500) {
            throw new MemoryRecordValidationException("size must be between 1 and 500");
        }
    }

    public int resolveTtl(Integer ttlSeconds) {
        int resolved = ttlSeconds == null ? properties.getDefaultTtlSeconds() : ttlSeconds;
        if (resolved < properties.getMinTtlSeconds() || resolved > properties.getMaxTtlSeconds()) {
            throw new MemoryRecordValidationException(
                    "ttlSeconds must be between " + properties.getMinTtlSeconds() + " and "
                            + properties.getMaxTtlSeconds());
        }
        return resolved;
    }

    private void validateNamespace(MemoryNamespace namespace) {
        if (properties.isRequireUserInNamespace() && namespace.user() == null) {
            throw new MemoryRecordValidationException("user segment is required in namespace");
        }
    }

    private void validateTtl(Integer ttlSeconds) {
        if (ttlSeconds == null) {
            return;
        }
        if (ttlSeconds < properties.getMinTtlSeconds() || ttlSeconds > properties.getMaxTtlSeconds()) {
            throw new MemoryRecordValidationException(
                    "ttlSeconds must be between " + properties.getMinTtlSeconds() + " and "
                            + properties.getMaxTtlSeconds());
        }
    }
}
