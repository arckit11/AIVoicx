package com.vnova.security;

/**
 * Holds tenant-level context information.
 */
public record TenantContext(
        String tenantId,
        String tenantName,
        String plan
) {
    public TenantContext {
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalArgumentException("tenantId must not be blank");
        }
    }
}
