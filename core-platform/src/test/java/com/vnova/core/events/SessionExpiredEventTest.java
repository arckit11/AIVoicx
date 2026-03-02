package com.vnova.core.events;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link SessionExpiredEvent}.
 */
class SessionExpiredEventTest {

    @Test
    @DisplayName("event should carry session, tenant, and correlation identifiers")
    void eventShouldCarryAllIdentifiers() {
        SessionExpiredEvent event = new SessionExpiredEvent("s-123", "t-abc", "corr-456");

        assertEquals("SESSION_EXPIRED", event.getEventType());
        assertEquals("SessionMemoryService", event.getSource());
        assertEquals("s-123", event.getSessionId());
        assertEquals("t-abc", event.getTenantId());
        assertEquals("corr-456", event.getCorrelationId());
        assertNotNull(event.getEventId(), "eventId should be auto-generated");
        assertNotNull(event.getTimestamp(), "timestamp should be auto-generated");
    }

    @Test
    @DisplayName("event should accept null correlation ID gracefully")
    void eventShouldAcceptNullCorrelationId() {
        SessionExpiredEvent event = new SessionExpiredEvent("s-1", "t-1", null);

        assertNull(event.getCorrelationId());
        assertEquals("s-1", event.getSessionId());
        assertEquals("t-1", event.getTenantId());
    }
}
