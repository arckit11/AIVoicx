package com.vnova.core.bootstrap.logging;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link LogContext} — verifies MDC fields are correctly
 * set and cleared for boot-level and request-level context.
 */
class LogContextTest {

    @AfterEach
    void cleanup() {
        MDC.clear();
    }

    // ── Boot Context ────────────────────────────────────────────────────────

    @Test
    void setBootContextPopulatesAllMdcFields() {
        LogContext.setBootContext("boot-123", "core-platform", "1.0.0", "LOCAL");

        assertEquals("boot-123", MDC.get(LogSchema.BOOT_INSTANCE_ID));
        assertEquals("core-platform", MDC.get(LogSchema.SERVICE_NAME));
        assertEquals("1.0.0", MDC.get(LogSchema.SERVICE_VERSION));
        assertEquals("LOCAL", MDC.get(LogSchema.ENVIRONMENT));
    }

    @Test
    void clearBootContextRemovesAllMdcFields() {
        LogContext.setBootContext("boot-123", "core-platform", "1.0.0", "LOCAL");
        LogContext.clearBootContext();

        assertNull(MDC.get(LogSchema.BOOT_INSTANCE_ID));
        assertNull(MDC.get(LogSchema.SERVICE_NAME));
        assertNull(MDC.get(LogSchema.SERVICE_VERSION));
        assertNull(MDC.get(LogSchema.ENVIRONMENT));
    }

    // ── Request Context ─────────────────────────────────────────────────────

    @Test
    void setRequestContextPopulatesTenantAndSession() {
        LogContext.setRequestContext("tenant-abc", "session-xyz");

        assertEquals("tenant-abc", MDC.get(LogSchema.TENANT_ID));
        assertEquals("session-xyz", MDC.get(LogSchema.SESSION_ID));
    }

    @Test
    void clearRequestContextRemovesTenantAndSession() {
        LogContext.setRequestContext("tenant-abc", "session-xyz");
        LogContext.clearRequestContext();

        assertNull(MDC.get(LogSchema.TENANT_ID));
        assertNull(MDC.get(LogSchema.SESSION_ID));
    }

    @Test
    void bootContextAndRequestContextAreIndependent() {
        LogContext.setBootContext("boot-123", "core-platform", "1.0.0", "LOCAL");
        LogContext.setRequestContext("tenant-abc", "session-xyz");

        // Clear only request context
        LogContext.clearRequestContext();

        // Boot context should remain
        assertEquals("boot-123", MDC.get(LogSchema.BOOT_INSTANCE_ID));
        assertEquals("core-platform", MDC.get(LogSchema.SERVICE_NAME));

        // Request context should be gone
        assertNull(MDC.get(LogSchema.TENANT_ID));
        assertNull(MDC.get(LogSchema.SESSION_ID));
    }
}
