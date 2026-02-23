package com.vnova.core;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the application context fails to load when required
 * configuration properties (service.name, service.version) are missing.
 */
class StartupFailureTest {

    @Test
    void contextFailsWithMissingRequiredConfig() {
        // Start the real application without application.yml so that
        // service.name / service.version are absent. The @Validated
        // CorePlatformProperties must prevent the context from loading.
        assertThrows(Exception.class, () -> new SpringApplicationBuilder(CorePlatformApplication.class)
                .properties(
                        "server.port=0",
                        "spring.main.web-application-type=reactive",
                        "spring.config.location=optional:classpath:/no-such-dir/")
                .run(),
                "Context should fail when service.name and service.version are missing");
    }
}
