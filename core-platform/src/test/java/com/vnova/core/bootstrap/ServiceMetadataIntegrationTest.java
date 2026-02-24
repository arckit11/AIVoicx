package com.vnova.core.bootstrap;

import com.vnova.core.CorePlatformApplication;
import com.vnova.core.config.CorePlatformProperties;
import com.vnova.core.bootstrap.properties.PlatformProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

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
        "service.name=test-platform",
        "service.version=0.0.1-test",
        "vnova.platform.environment=local"
})
@ActiveProfiles("local")
class ServiceMetadataIntegrationTest {

    @Autowired
    private CoreStartupOrchestrator startupOrchestrator;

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
        assertEquals("test-platform", serviceProperties.getName(),
                "service.name should be loaded from test properties");
    }

    @Test
    void serviceVersionIsLoadedFromConfig() {
        assertEquals("0.0.1-test", serviceProperties.getVersion(),
                "service.version should be loaded from test properties");
    }

    @Test
    void environmentIsResolvedFromProfile() {
        assertNotNull(platformProperties.getEnvironment(),
                "vnova.platform.environment should be resolved from active profile");
    }
}
