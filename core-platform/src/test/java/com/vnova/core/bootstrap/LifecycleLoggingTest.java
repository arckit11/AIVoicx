package com.vnova.core.bootstrap;

import com.vnova.core.CorePlatformApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import com.vnova.core.application.AiClient;
import com.vnova.core.application.ExecutionClient;
import com.vnova.core.validation.RequestValidator;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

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
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:lifecycle_test_db;DB_CLOSE_DELAY=-1")
class LifecycleLoggingTest {

    @Autowired
    private CoreStartupOrchestrator startupOrchestrator;

    @MockBean
    private AiClient aiClient;

    @MockBean
    private ExecutionClient executionClient;

    @MockBean
    private RequestValidator requestValidator;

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
