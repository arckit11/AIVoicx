package com.vnova.core.events;

import com.vnova.observability.event.BaseEvent;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventTimeProvider;

/**
 * Emitted when a tenant attempts to access data that belongs to another tenant.
 *
 * Carries both requested and actual tenant IDs, a target entity ID, and
 * tenant context for audit trails.
 */
public class TenantAccessViolationEvent extends BaseEvent {

    private static final String EVENT_TYPE = "TENANT_ACCESS_VIOLATION";
    private static final String SOURCE = "TenantSecurityScanner";

    private final String entityId;
    private final String requestedTenantId;
    private final String actualTenantId;
    private final String tenantId;
    private final String correlationId;

    public TenantAccessViolationEvent(String entityId, String requestedTenantId, String actualTenantId,
            String correlationId) {
        this(entityId, requestedTenantId, actualTenantId, requestedTenantId, correlationId);
    }

    public TenantAccessViolationEvent(String entityId, String requestedTenantId, String actualTenantId,
            String tenantId, String correlationId) {
        super(SOURCE, new EventIdGenerator(), new EventTimeProvider());
        this.entityId = entityId;
        this.requestedTenantId = requestedTenantId;
        this.actualTenantId = actualTenantId;
        this.tenantId = tenantId;
        this.correlationId = correlationId;
    }

    @Override
    public String getEventType() {
        return EVENT_TYPE;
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

    public String getTenantId() {
        return tenantId;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    /**
     * @deprecated use {@link #getEntityId()}
     */
    @Deprecated
    public String getSessionId() {
        return entityId;
    }

    /**
     * @deprecated use {@link #getRequestedTenantId()}
     */
    @Deprecated
    public String getRequestTenantId() {
        return requestedTenantId;
    }

    /**
     * @deprecated use {@link #getActualTenantId()}
     */
    @Deprecated
    public String getSessionTenantId() {
        return actualTenantId;
    }
}