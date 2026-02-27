package com.vnova.core.memory.event;

import com.vnova.core.events.EventPublisher;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

/**
 * Test factory for creating a no-op MemoryEventPublisher that does not
 * require TenantContextHolder to be set.
 * Uses SimpleMeterRegistry for metric recording in tests.
 */
public final class TestMemoryEventPublisherFactory {

    private TestMemoryEventPublisherFactory() {
        // Utility class
    }

    /**
     * Creates a MemoryEventPublisher backed by a no-op event publisher
     * and a SimpleMeterRegistry. Suitable for unit tests where tenant
     * context is pre-set via TenantContextHolder.
     */
    public static MemoryEventPublisher create() {
        EventPublisher noOpPublisher = event -> {
            /* no-op for tests */ };
        MeterRegistry testRegistry = new SimpleMeterRegistry();
        return new MemoryEventPublisher(noOpPublisher, testRegistry);
    }
}
