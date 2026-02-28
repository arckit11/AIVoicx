package com.vnova.core.memory.guard;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.vnova.core.exception.TenantAccessViolationException;

/**
 * Stateless component that centralizes tenant validation for all memory
 * operations.
 * 
 * This guard layer ensures that no memory operation can access data belonging
 * to
 * a different tenant. All tenant access checks are performed in a consistent
 * manner
 * through this component.
 */
@Component
public class MemoryAccessValidator {

    private static final Logger log = LoggerFactory.getLogger(MemoryAccessValidator.class);

    /**
     * Validates that the current tenant context has access to an entity with the
     * given
     * tenant ID.
     *
     * @param entityTenantId the tenant ID of the entity being accessed
     * @throws MissingTenantContextException  if no tenant context is set
     * @throws TenantAccessViolationException if the entity's tenant doesn't match
     *                                        the current tenant
     */
    public void validateTenantAccess(String entityTenantId, String authenticatedTenantId) {
        if (authenticatedTenantId == null || authenticatedTenantId.isBlank()) {
            throw new IllegalArgumentException("Authenticated tenant ID cannot be null or blank");
        }

        if (!authenticatedTenantId.equals(entityTenantId)) {
            log.warn("Security Alert: Tenant access violation. Current tenant: {}, Entity tenant: {}",
                    authenticatedTenantId, entityTenantId);
            throw new com.vnova.core.exception.TenantAccessViolationException(null, authenticatedTenantId,
                    entityTenantId);
        }
    }

    /**
     * Validates that the current tenant context has access to an entity for a
     * specific session.
     *
     * @param sessionId             the session ID being accessed
     * @param entityTenantId        the tenant ID of the entity being accessed
     * @param authenticatedTenantId the tenant ID from the authenticated context
     * @throws TenantAccessViolationException if the entity's tenant doesn't match
     *                                        the current tenant
     */
    public void validateTenantAccessForSession(String sessionId, String entityTenantId, String authenticatedTenantId) {
        if (authenticatedTenantId == null || authenticatedTenantId.isBlank()) {
            throw new IllegalArgumentException("Authenticated tenant ID cannot be null or blank");
        }

        if (!authenticatedTenantId.equals(entityTenantId)) {
            log.warn("Security Alert: Tenant access violation for session {}. Current tenant: {}, Entity tenant: {}",
                    sessionId, authenticatedTenantId, entityTenantId);
            throw new com.vnova.core.exception.TenantAccessViolationException(sessionId, authenticatedTenantId,
                    entityTenantId);
        }
    }
}
