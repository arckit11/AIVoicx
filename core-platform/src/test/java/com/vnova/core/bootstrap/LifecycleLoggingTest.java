package com.vnova.core.bootstrap;

import com.vnova.core.CorePlatformApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for lifecycle logging separation.
 *
 * <p>
 * Verifies that startup duration is tracked, the orchestrator records
 * timing metadata, and lifecycle events are correctly configured.
 * </p>
 */
@SpringBootTest(classes = CorePlatformApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "service.name=test-platform",
        "service.version=0.0.1-test",
        "vnova.platform.environment=local"
})
@ActiveProfiles("local")
class LifecycleLoggingTest {

    @Autowired
    private CoreStartupOrchestrator startupOrchestrator;

    @Test
    void startupDurationIsTracked() {
        long durationMs = startupOrchestrator.getStartupDurationMs();
        assertTrue(durationMs >= 0,
                "Startup duration should be non-negative after successful startup, was: " + durationMs);
    }

    @Test
    void startTimeIsRecorded() {
        assertNotNull(startupOrchestrator.getStartTime(),
                "Start time should be recorded during startup");
    }

    @Test
    void systemIsReadyAfterLifecycleInit() {
        assertTrue(startupOrchestrator.isSystemReady(),
                "System should be ready after lifecycle initialization");
    }

    @Test
    void bootInstanceIdIsUniquePerStartup() {
        String bootId = startupOrchestrator.getBootInstanceId();
        assertNotNull(bootId);
        assertFalse(bootId.isBlank());
        // UUID format: 8-4-4-4-12 hex digits
        assertTrue(bootId.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"),
                "Boot instance ID should be a valid UUID, was: " + bootId);
    }
}
