package com.vnova.core;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the application fails to start when required configuration is
 * missing.
 */
class MissingConfigFailureTest {

    @Test
    void failsWhenServiceConfigIsMissing() {
        // Point spring.config.location at a non-existent (optional) directory so
        // application.yml is NOT loaded. Without service.name / service.version the
        // @Validated @ConfigurationProperties must cause immediate startup failure.
        Exception ex = assertThrows(Exception.class, () -> {
            new SpringApplicationBuilder(CorePlatformApplication.class)
                    .properties(
                            "server.port=0",
                            "spring.main.web-application-type=reactive",
                            "spring.config.location=optional:classpath:/no-such-dir/")
                    .run();
        });
        assertNotNull(ex, "Application should fail when service.name and service.version are missing");
    }
}
