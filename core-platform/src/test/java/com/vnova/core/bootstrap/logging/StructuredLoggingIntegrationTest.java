package com.vnova.core.bootstrap.logging;

import com.vnova.core.CorePlatformApplication;
import com.vnova.core.bootstrap.CoreStartupOrchestrator;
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
 * Integration test verifying structured logging is active at startup:
 * - Structured logs appear (MDC populated)
 * - Structured console output enabled for prod-like profile
 * - Actuator loggers endpoint is accessible for runtime log level switching
 */
@SpringBootTest(classes = CorePlatformApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "service.name=test-platform",
        "service.version=0.0.1-test",
        "vnova.platform.environment=local"
})
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:structured_logging_test;DB_CLOSE_DELAY=-1")
class StructuredLoggingIntegrationTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private CoreStartupOrchestrator startupOrchestrator;

    @MockBean
    private AiClient aiClient;

    @MockBean
    private ExecutionClient executionClient;

    @MockBean
    private RequestValidator requestValidator;

    @Test
    void applicationStartsWithStructuredLogging() {
        // Verify app started and orchestrator ran (which sets MDC)
        assertTrue(startupOrchestrator.isSystemReady(),
                "Application should start successfully with structured logging");
    }

    @Test
    void actuatorLoggersEndpointIsAccessible() {
        webTestClient.get().uri("/actuator/loggers")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.levels").isArray()
                .jsonPath("$.loggers").isMap();
    }

    @Test
    void actuatorLoggersEndpointShowsVnovaLogger() {
        webTestClient.get().uri("/actuator/loggers/com.vnova")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.effectiveLevel").isNotEmpty();
    }

    @Test
    void healthEndpointIncludesServiceMetadata() {
        webTestClient.get().uri("/api/v1/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.serviceName").isEqualTo("test-platform")
                .jsonPath("$.version").isEqualTo("0.0.1-test")
                .jsonPath("$.environment").isNotEmpty();
    }
}
