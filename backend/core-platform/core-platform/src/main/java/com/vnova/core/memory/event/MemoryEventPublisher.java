package com.vnova.core.memory.event;

import com.vnova.core.events.PlatformEventDispatcher;
import com.vnova.observability.logging.LogConstants;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Publisher for memory observability events and metrics.
 * Uses low-cardinality tags only (operation/outcome) for Prometheus safety.
 */
@Component
public class MemoryEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(MemoryEventPublisher.class);
    private static final String OPERATIONS_METRIC = "vnova_memory_operations_total";
    private static final String CONTEXT_ENTRIES_METRIC = "vnova_memory_context_entries";
    private static final String CURRENT_CONTEXT_ENTRIES_METRIC = "vnova_memory_context_entries_current";
    private static final String EVENT_PUBLISH_FAILURE_METRIC = "vnova_memory_event_publish_failures_total";

    private final PlatformEventDispatcher eventDispatcher;
    private final MeterRegistry meterRegistry;
    private final AtomicLong currentContextEntries;
    private final com.vnova.observability.event.EventIdGenerator idGenerator;
    private final com.vnova.observability.event.EventTimeProvider timeProvider;

    public MemoryEventPublisher(
            PlatformEventDispatcher eventDispatcher,
            MeterRegistry meterRegistry,
            com.vnova.observability.event.EventIdGenerator idGenerator,
            com.vnova.observability.event.EventTimeProvider timeProvider) {
        this.eventDispatcher = eventDispatcher;
        this.meterRegistry = meterRegistry;
        this.idGenerator = idGenerator;
        this.timeProvider = timeProvider;
        this.currentContextEntries = new AtomicLong(0L);
        Gauge.builder(CURRENT_CONTEXT_ENTRIES_METRIC, currentContextEntries, AtomicLong::doubleValue)
                .description("Latest observed context map size in entries")
                .register(meterRegistry);
    }

    public void publishRead(String sessionId, String snapshotId) {
        publishSuccess(resolveTenantFromContext(), sessionId, MemoryOperationType.READ, null);
    }

    public void publishWrite(String sessionId, String turnId, String role) {
        publishSuccess(resolveTenantFromContext(), sessionId, MemoryOperationType.WRITE, null);
    }

    public void publishPurge(String sessionId) {
        publishSuccess(resolveTenantFromContext(), sessionId, MemoryOperationType.PURGE, 0);
    }

    public void publishSuccess(
            String tenantId,
            String sessionId,
            MemoryOperationType operation,
            Integer contextEntries) {
        publish(tenantId, sessionId, operation, MemoryOperationOutcome.SUCCESS, contextEntries, null);
    }

    public void publishFailure(
            String tenantId,
            String sessionId,
            MemoryOperationType operation,
            Throwable error) {
        publish(tenantId, sessionId, operation, MemoryOperationOutcome.FAILURE, null, error);
    }

    private void publish(
            String tenantId,
            String sessionId,
            MemoryOperationType operation,
            MemoryOperationOutcome outcome,
            Integer contextEntries,
            Throwable error) {
        if (isBlank(tenantId) || isBlank(sessionId) || operation == null || outcome == null) {
            log.warn("Skipping memory observability publish due to invalid event arguments");
            return;
        }

        String correlationId = resolveCorrelationId(sessionId);
        String errorType = error != null ? error.getClass().getSimpleName() : null;
        String errorMessage = error != null ? error.getMessage() : null;

        MemoryOperationEvent event;
        try {
            event = new MemoryOperationEvent(
                    correlationId,
                    tenantId,
                    sessionId,
                    operation,
                    outcome,
                    contextEntries,
                    errorType,
                    errorMessage,
                    idGenerator,
                    timeProvider);
        } catch (RuntimeException ex) {
            log.warn("Skipping invalid memory observability event for session {}", sessionId, ex);
            return;
        }

        try {
            eventDispatcher.publish(event);
        } catch (RuntimeException publishError) {
            Counter.builder(EVENT_PUBLISH_FAILURE_METRIC)
                    .description("Total memory event publish failures")
                    .tag("operation", operation.metricTagValue())
                    .register(meterRegistry)
                    .increment();
            log.error("Failed to publish memory observability event for session {}", sessionId, publishError);
        }

        Counter.builder(OPERATIONS_METRIC)
                .description("Total memory operations by operation type and outcome")
                .tag("operation", operation.metricTagValue())
                .tag("outcome", outcome.metricTagValue())
                .register(meterRegistry)
                .increment();

        if (event.getContextEntries() != null) {
            DistributionSummary.builder(CONTEXT_ENTRIES_METRIC)
                    .description("Observed memory context size in entries")
                    .baseUnit("entries")
                    .tag("operation", operation.metricTagValue())
                    .register(meterRegistry)
                    .record(event.getContextEntries());
            currentContextEntries.set(event.getContextEntries());
        }
    }

    private String resolveTenantFromContext() {
        return MDC.get(LogConstants.TENANT_ID);
    }

    private String resolveCorrelationId(String sessionId) {
        String requestId = MDC.get(LogConstants.REQUEST_ID);
        if (!isBlank(requestId)) {
            return requestId;
        }
        return sessionId;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
