package com.vnova.core.memory.event;

import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.events.EventPublisher;
import com.vnova.observability.event.BaseEvent;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.MDC;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class MemoryEventPublisherTest {

    private EventPublisher eventPublisher;
    private SimpleMeterRegistry meterRegistry;
    private MemoryEventPublisher publisher;

    @BeforeEach
    void setUp() {
        eventPublisher = mock(EventPublisher.class);
        meterRegistry = new SimpleMeterRegistry();
        publisher = new MemoryEventPublisher(eventPublisher, meterRegistry);
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
        MDC.clear();
    }

    @Test
    @DisplayName("publishSuccess should emit memory operation event and safe-tagged metrics")
    void publishSuccessShouldEmitEventAndMetrics() {
        publisher.publishSuccess("tenant-a", "session-a", MemoryOperationType.UPDATE_CONTEXT, 7);

        ArgumentCaptor<BaseEvent> eventCaptor = ArgumentCaptor.forClass(BaseEvent.class);
        verify(eventPublisher, times(1)).publish(eventCaptor.capture());
        MemoryOperationEvent event = (MemoryOperationEvent) eventCaptor.getValue();

        assertEquals(MemoryOperationType.UPDATE_CONTEXT, event.getOperation());
        assertEquals(MemoryOperationOutcome.SUCCESS, event.getOutcome());
        assertEquals("tenant-a", event.getTenantId());
        assertEquals("session-a", event.getSessionId());
        assertEquals("session-a", event.getCorrelationId());
        assertEquals(7, event.getContextEntries());
        assertNull(event.getErrorType());

        Counter counter = meterRegistry.get("vnova_memory_operations_total")
                .tag("operation", "update_context")
                .tag("outcome", "success")
                .counter();
        assertEquals(1.0d, counter.count());

        assertFalse(counter.getId().getTags().stream().anyMatch(tag -> "tenantId".equals(tag.getKey())),
                "tenantId must not be used as metric tag");

        assertEquals(1.0d, meterRegistry.get("vnova_memory_context_entries").summary().count());
        assertEquals(7.0d, meterRegistry.get("vnova_memory_context_entries_current").gauge().value());
    }

    @Test
    @DisplayName("publishFailure should emit failure event and increment failure metric")
    void publishFailureShouldEmitFailureEventAndMetric() {
        RuntimeException failure = new RuntimeException("store unavailable");

        publisher.publishFailure("tenant-b", "session-b", MemoryOperationType.WRITE, failure);

        ArgumentCaptor<BaseEvent> eventCaptor = ArgumentCaptor.forClass(BaseEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        MemoryOperationEvent event = (MemoryOperationEvent) eventCaptor.getValue();

        assertEquals(MemoryOperationOutcome.FAILURE, event.getOutcome());
        assertEquals("RuntimeException", event.getErrorType());
        assertEquals("store unavailable", event.getErrorMessage());

        Counter counter = meterRegistry.get("vnova_memory_operations_total")
                .tag("operation", "write")
                .tag("outcome", "failure")
                .counter();
        assertEquals(1.0d, counter.count());
    }

    @Test
    @DisplayName("publishSuccess should use MDC requestId as correlation id when present")
    void publishSuccessShouldUseMdcRequestId() {
        MDC.put("requestId", "corr-42");

        publisher.publishSuccess("tenant-c", "session-c", MemoryOperationType.READ, 2);

        ArgumentCaptor<BaseEvent> eventCaptor = ArgumentCaptor.forClass(BaseEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        MemoryOperationEvent event = (MemoryOperationEvent) eventCaptor.getValue();
        assertEquals("corr-42", event.getCorrelationId());
    }

    @Test
    @DisplayName("compatibility publishRead should be no-op without tenant context")
    void compatibilityPublishReadShouldBeNoopWithoutTenantContext() {
        assertDoesNotThrow(() -> publisher.publishRead("session-z", "snapshot-z"));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("publish should continue when downstream event publisher throws")
    void publishShouldContinueWhenEventPublisherThrows() {
        doThrow(new IllegalStateException("publisher down")).when(eventPublisher).publish(any(BaseEvent.class));

        assertDoesNotThrow(() -> publisher.publishSuccess("tenant-d", "session-d", MemoryOperationType.PURGE, 0));

        Counter failureCounter = meterRegistry.get("vnova_memory_event_publish_failures_total")
                .tag("operation", "purge")
                .counter();
        assertEquals(1.0d, failureCounter.count());

        Counter operationsCounter = meterRegistry.get("vnova_memory_operations_total")
                .tag("operation", "purge")
                .tag("outcome", "success")
                .counter();
        assertEquals(1.0d, operationsCounter.count());
    }

    @Test
    @DisplayName("compatibility publish methods should read tenant from tenant context")
    void compatibilityPublishMethodsShouldResolveTenantFromContext() {
        TenantContextHolder.set(new TenantContext("tenant-t", "session-t"));

        publisher.publishRead("session-t", "snap");
        publisher.publishWrite("session-t", "turn", "assistant");
        publisher.publishPurge("session-t");

        verify(eventPublisher, times(3)).publish(any(BaseEvent.class));
        assertTrue(meterRegistry.get("vnova_memory_operations_total").counters().size() >= 3);
    }
}
