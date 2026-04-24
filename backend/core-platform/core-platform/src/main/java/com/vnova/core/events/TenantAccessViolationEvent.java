package com.vnova.core.events;

import com.vnova.core.authorization.RequestContext;
import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventNaming;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Emitted when a tenant attempts to access data that belongs to another tenant.
 *
 * Carries both requested and actual tenant IDs, a target entity ID, and
 * tenant context for audit trails.
 */
public class TenantAccessViolationEvent extends BaseEvent {

    private final String entityId;
    private final String requestedTenantId;
    private final String actualTenantId;

    public TenantAccessViolationEvent(String entityId, String requestedTenantId, String actualTenantId,
                                    RequestContext ctx, EventIdGenerator idGenerator, EventTimeProvider timeProvider) {
        super("TenantSecurityScanner", ctx.correlationId(), ctx.sessionId(), ctx.tenantId(), idGenerator, timeProvider);
        this.entityId = entityId;
        this.requestedTenantId = requestedTenantId;
        this.actualTenantId = actualTenantId;
    }

    @Override
    public String getEventType() {
        return EventNaming.SYSTEM_SECURITY_VIOLATION;
    }

    @Override
    public String getCategory() {
        return EventNaming.CATEGORY_SYSTEM;
    }

    @Override
    public boolean isPersistent() {
        return true;
    }

    @Override
    public boolean isSynchronous() {
        return true; // Security violations should be processed synchronously
    }

    public String getEntityId() {
        return entityId;
    }

    public String getRequestedTenantId() {
        return requestedTenantId;
    }

    public String getActualTenantId() {
        return actualTenantId;
    }
}