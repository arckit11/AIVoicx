package com.vnova.core.memory.event;

import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.exception.MissingTenantContextException;
import com.vnova.core.events.EventPublisher;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Tenant-aware publisher for memory domain events and metrics.
 *
 * <p>
 * Every publish method:
 * </p>
 * <ol>
 * <li>Resolves tenantId from TenantContextHolder (fails fast if missing)</li>
 * <li>Validates tenantId is non-blank before metric emission</li>
 * <li>Constructs a tenant-bound event (BaseMemoryEvent enforces non-blank)</li>
 * <li>Publishes the event via EventPublisher</li>
 * <li>Records the metric with tenant tag</li>
 * </ol>
 *
 * <p>
 * No event or metric is emitted without verified, non-blank tenant context.
 * </p>
 */
@Component
public class MemoryEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(MemoryEventPublisher.class);

    private final EventPublisher eventPublisher;
    private final MeterRegistry meterRegistry;

    public MemoryEventPublisher(EventPublisher eventPublisher, MeterRegistry meterRegistry) {
        this.eventPublisher = eventPublisher;
        this.meterRegistry = meterRegistry;
    }

    public void publishRead(String sessionId, String snapshotId) {
        String tenantId = resolveAndValidateTenant();

        MemoryReadEvent event = new MemoryReadEvent(tenantId, sessionId, snapshotId);
        eventPublisher.publish(event);
        recordMetric("memory.read.count", "Number of memory snapshot reads", tenantId);

        log.debug("Published MEMORY_READ event for session {}", sessionId);
    }

    public void publishWrite(String sessionId, String turnId, String role) {
        String tenantId = resolveAndValidateTenant();

        MemoryWriteEvent event = new MemoryWriteEvent(tenantId, sessionId, turnId, role);
        eventPublisher.publish(event);
        recordMetric("memory.write.count", "Number of conversation turns written", tenantId);

        log.debug("Published MEMORY_WRITE event for session {}, role={}", sessionId, role);
    }

    public void publishPurge(String sessionId) {
        String tenantId = resolveAndValidateTenant();

        MemoryPurgeEvent event = new MemoryPurgeEvent(tenantId, sessionId);
        eventPublisher.publish(event);
        recordMetric("memory.purge.count", "Number of session purges", tenantId);

        log.debug("Published MEMORY_PURGE event for session {}", sessionId);
    }

    private String resolveAndValidateTenant() {
        final String tenantId;
        try {
            tenantId = TenantContextHolder.getTenantId();
        } catch (MissingTenantContextException ex) {
            throw new IllegalStateException("Tenant context is missing — cannot publish memory events or metrics", ex);
        }

        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalStateException("Resolved tenantId is null or blank — cannot publish memory events or metrics");
        }
        return tenantId;
    }

    private void recordMetric(String name, String description, String tenantId) {
        Counter.builder(name)
                .description(description)
                .tag("tenantId", tenantId)
                .register(meterRegistry)
                .increment();
    }
}
