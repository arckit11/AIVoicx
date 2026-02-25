package com.vnova.core.memory;

import com.vnova.contracts.memory.SessionContext;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the SessionContext shared contract.
 */
class SessionContextTest {

    @Test
    void shouldCreateWithAllFields() {
        Instant now = Instant.now();
        SessionContext ctx = new SessionContext("s1", "user1", "tenant1", now, 5, Map.of("lang", "ar"));

        assertEquals("s1", ctx.sessionId());
        assertEquals("user1", ctx.userId());
        assertEquals("tenant1", ctx.tenantId());
        assertEquals(now, ctx.sessionStartedAt());
        assertEquals(5, ctx.turnCount());
        assertEquals("ar", ctx.attributes().get("lang"));
    }

    @Test
    void shouldDefaultNullTimestampToNow() {
        SessionContext ctx = new SessionContext("s1", null, null, null, 0, null);

        assertNotNull(ctx.sessionStartedAt(), "sessionStartedAt should default to now");
        assertNotNull(ctx.attributes(), "attributes should default to empty map");
        assertTrue(ctx.attributes().isEmpty());
    }

    @Test
    void shouldCreateViaConvenienceFactory() {
        Instant started = Instant.parse("2026-01-01T00:00:00Z");
        SessionContext ctx = SessionContext.of("s2", "user2", "tenant2", started, 10);

        assertEquals("s2", ctx.sessionId());
        assertEquals("user2", ctx.userId());
        assertEquals("tenant2", ctx.tenantId());
        assertEquals(started, ctx.sessionStartedAt());
        assertEquals(10, ctx.turnCount());
        assertTrue(ctx.attributes().isEmpty());
    }

    @Test
    void shouldAllowNullUserIdAndTenantId() {
        SessionContext ctx = SessionContext.of("s3", null, null, Instant.now(), 0);

        assertNull(ctx.userId());
        assertNull(ctx.tenantId());
    }
}
