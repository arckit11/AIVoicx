package com.vnova.core;

import com.vnova.core.bootstrap.CoreStartupOrchestrator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the application context loads successfully with valid configuration.
 */
@SpringBootTest(classes = CorePlatformApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "service.name=test-platform",
        "service.version=0.0.1-test",
        "vnova.platform.environment=local"
})
@ActiveProfiles("local")
class CorePlatformApplicationTest {

    @Autowired
    private CoreStartupOrchestrator startupOrchestrator;

    @Test
    void contextLoads() {
        assertNotNull(startupOrchestrator, "CoreStartupOrchestrator should be wired");
    }

    @Test
    void systemIsReadyAfterStartup() {
        assertTrue(startupOrchestrator.isSystemReady(),
                "systemReady should be true after successful startup");
    }
}
