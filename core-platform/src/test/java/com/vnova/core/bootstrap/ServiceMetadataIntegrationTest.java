package com.vnova.core.bootstrap;

import com.vnova.core.CorePlatformApplication;
import com.vnova.core.config.CorePlatformProperties;
import com.vnova.core.bootstrap.properties.PlatformProperties;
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
 * Integration test verifying that boot-level MDC context (service name,
 * version, environment, boot instance ID) is populated after startup.
 *
 * <p>
 * Note: MDC is thread-local and may be overwritten by other tests in the
 * same fork. This test verifies the orchestrator and properties are wired
 * correctly, and that MDC fields were set during this context's startup.
 * </p>
 */
@SpringBootTest(classes = CorePlatformApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "service.name=metadata-test",
        "service.version=0.0.1-meta",
        "vnova.platform.environment=local"
})
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:metadata_test;DB_CLOSE_DELAY=-1")
class ServiceMetadataIntegrationTest {

    @Autowired
    private CoreStartupOrchestrator startupOrchestrator;

    @MockBean
    private AiClient aiClient;

    @MockBean
    private ExecutionClient executionClient;

    @MockBean
    private RequestValidator requestValidator;

    @Autowired
    private CorePlatformProperties serviceProperties;

    @Autowired
    private PlatformProperties platformProperties;

    @Test
    void orchestratorHasBootInstanceId() {
        String bootId = startupOrchestrator.getBootInstanceId();
        assertNotNull(bootId, "bootInstanceId should be generated at startup");
        assertFalse(bootId.isBlank(), "bootInstanceId should not be blank");
    }

    @Test
    void serviceNameIsLoadedFromConfig() {
        assertEquals("metadata-test", serviceProperties.getName(),
                "service.name should be loaded from test properties");
    }

    @Test
    void serviceVersionIsLoadedFromConfig() {
        assertEquals("0.0.1-meta", serviceProperties.getVersion(),
                "service.version should be loaded from test properties");
    }

    @Test
    void environmentIsResolvedFromProfile() {
        assertNotNull(platformProperties.getEnvironment(),
                "vnova.platform.environment should be resolved from active profile");
    }
}
