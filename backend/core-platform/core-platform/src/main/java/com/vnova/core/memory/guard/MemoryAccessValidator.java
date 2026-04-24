package com.vnova.core.memory.guard;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.vnova.core.events.PlatformEventDispatcher;
import com.vnova.core.events.TenantAccessViolationEvent;
import com.vnova.core.exception.TenantAccessDeniedException;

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
    private static final String UNKNOWN_ENTITY_ID = "N/A";
    private final PlatformEventDispatcher eventDispatcher;
    private final com.vnova.observability.event.EventIdGenerator idGenerator;
    private final com.vnova.observability.event.EventTimeProvider timeProvider;

    public MemoryAccessValidator(
            PlatformEventDispatcher eventDispatcher,
            com.vnova.observability.event.EventIdGenerator idGenerator,
            com.vnova.observability.event.EventTimeProvider timeProvider) {
        this.eventDispatcher = eventDispatcher;
        this.idGenerator = idGenerator;
        this.timeProvider = timeProvider;
    }

    /**
     * Validates that the current tenant context has access to an entity with the
     * given tenant ID.
     *
     * @param entityTenantId        the tenant ID of the entity being accessed
     * @param authenticatedTenantId the tenant ID from the authenticated context
     * @throws TenantAccessDeniedException if the entity's tenant doesn't match
     *                                     the current tenant
     */
    public void validateTenantAccess(String entityTenantId, String authenticatedTenantId) {
        if (authenticatedTenantId == null || authenticatedTenantId.isBlank()) {
            throw new IllegalArgumentException("Authenticated tenant ID cannot be null or blank");
        }

        if (!authenticatedTenantId.equals(entityTenantId)) {
            log.warn("Security Alert: Tenant access violation. Current tenant: {}, Entity tenant: {}",
                    authenticatedTenantId, entityTenantId);
            eventDispatcher.publish(ctx -> new TenantAccessViolationEvent(
                    UNKNOWN_ENTITY_ID,
                    ctx.withTenantId(authenticatedTenantId),
                    entityTenantId,
                    authenticatedTenantId,
                    null,
                    idGenerator,
                    timeProvider)).block();
            throw new TenantAccessDeniedException(UNKNOWN_ENTITY_ID, authenticatedTenantId, entityTenantId);
        }
    }

    /**
     * Validates that the current tenant context has access to an entity for a
     * specific session.
     *
     * @param sessionId             the session ID being accessed
     * @param entityTenantId        the tenant ID of the entity being accessed
     * @param authenticatedTenantId the tenant ID from the authenticated context
     * @throws TenantAccessDeniedException if the entity's tenant doesn't match
     *                                     the current tenant
     */
    public void validateTenantAccessForSession(String sessionId, String entityTenantId, String authenticatedTenantId) {
        if (authenticatedTenantId == null || authenticatedTenantId.isBlank()) {
            throw new IllegalArgumentException("Authenticated tenant ID cannot be null or blank");
        }

        if (!authenticatedTenantId.equals(entityTenantId)) {
            log.warn("Security Alert: Tenant access violation for session {}. Current tenant: {}, Entity tenant: {}",
                    sessionId, authenticatedTenantId, entityTenantId);
            eventDispatcher.publish(ctx -> new TenantAccessViolationEvent(
                    sessionId,
                    ctx.withSessionId(sessionId).withTenantId(authenticatedTenantId),
                    entityTenantId,
                    authenticatedTenantId,
                    null,
                    idGenerator,
                    timeProvider)).block();
            throw new TenantAccessDeniedException(sessionId, authenticatedTenantId, entityTenantId);
        }
    }
}
