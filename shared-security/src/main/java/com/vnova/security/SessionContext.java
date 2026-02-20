package com.vnova.security;

import java.time.Instant;

/**
 * Holds session-level context information.
 */
public record SessionContext(
        String sessionId,
        String userId,
        String tenantId,
        Instant createdAt
) {
    public SessionContext {
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("sessionId must not be blank");
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
