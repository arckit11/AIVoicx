package com.vnova.core.memory.guard;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.events.TenantAccessViolationEvent;
import com.vnova.core.exception.MissingTenantContextException;
import com.vnova.core.exception.TenantAccessDeniedException;

/**
 * Stateless component that centralizes tenant validation for all memory operations.
 * 
 * This guard layer ensures that no memory operation can access data belonging to
 * a different tenant. All tenant access checks are performed in a consistent manner
 * through this component.
 */
@Component
public class MemoryAccessValidator {

    private static final Logger log = LoggerFactory.getLogger(MemoryAccessValidator.class);
    private static final String UNKNOWN_ENTITY_ID = "N/A";
    private final EventPublisher eventPublisher;

    public MemoryAccessValidator(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    /**
     * Validates that the current tenant context has access to an entity with the given
     * tenant ID.
     *
     * @param entityTenantId the tenant ID of the entity being accessed
     * @throws MissingTenantContextException if no tenant context is set
     * @throws TenantAccessDeniedException if the entity's tenant doesn't match the current tenant
     */
    public void validateTenantAccess(String entityTenantId) {
        String currentTenantId = getCurrentTenantId();

        if (!currentTenantId.equals(entityTenantId)) {
            log.warn("Security Alert: Tenant access violation. Current tenant: {}, Entity tenant: {}",
                    currentTenantId, entityTenantId);
            String entityId = TenantContextHolder.getSessionId();
            if (entityId == null || entityId.isBlank()) {
                entityId = UNKNOWN_ENTITY_ID;
            }
            eventPublisher.publish(new TenantAccessViolationEvent(
                    entityId,
                    currentTenantId,
                    entityTenantId,
                    currentTenantId,
                    null));
            throw new TenantAccessDeniedException(entityId, currentTenantId, entityTenantId);
        }
    }

    /**
     * Validates that the current tenant context has access to an entity for a specific session.
     *
     * @param sessionId the session ID being accessed
     * @param entityTenantId the tenant ID of the entity being accessed
     * @throws MissingTenantContextException if no tenant context is set
     * @throws TenantAccessDeniedException if the entity's tenant doesn't match the current tenant
     */
    public void validateTenantAccessForSession(String sessionId, String entityTenantId) {
        String currentTenantId = getCurrentTenantId();

        if (!currentTenantId.equals(entityTenantId)) {
            log.warn("Security Alert: Tenant access violation for session {}. Current tenant: {}, Entity tenant: {}",
                    sessionId, currentTenantId, entityTenantId);
            eventPublisher.publish(new TenantAccessViolationEvent(
                    sessionId,
                    currentTenantId,
                    entityTenantId,
                    currentTenantId,
                    null));
            throw new TenantAccessDeniedException(sessionId, currentTenantId, entityTenantId);
        }
    }

    /**
     * Retrieves the current tenant ID from the TenantContextHolder.
     *
     * @return the current tenant ID
     * @throws MissingTenantContextException if no tenant context is set
     * @throws IllegalStateException if the tenant ID is null or blank
     */
    private String getCurrentTenantId() {
        String tenantId = TenantContextHolder.get().getTenantId();

        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalStateException("Tenant ID cannot be null or blank in current context");
        }

        return tenantId;
    }
}
