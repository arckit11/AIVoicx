package com.vnova.core.bootstrap.logging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link LogSchema} — verifies constant values match
 * the expected MDC key names used in logback configuration.
 */
class LogSchemaTest {

    @Test
    void bootInstanceIdFieldName() {
        assertEquals("bootInstanceId", LogSchema.BOOT_INSTANCE_ID);
    }

    @Test
    void serviceNameFieldName() {
        assertEquals("service.name", LogSchema.SERVICE_NAME);
    }

    @Test
    void serviceVersionFieldName() {
        assertEquals("service.version", LogSchema.SERVICE_VERSION);
    }

    @Test
    void environmentFieldName() {
        assertEquals("environment", LogSchema.ENVIRONMENT);
    }

    @Test
    void tenantIdFieldName() {
        assertEquals("tenantId", LogSchema.TENANT_ID);
    }

    @Test
    void sessionIdFieldName() {
        assertEquals("sessionId", LogSchema.SESSION_ID);
    }

    @Test
    void bootTagValue() {
        assertEquals("[BOOT]", LogSchema.BOOT_TAG);
    }
}
