package com.vnova.core;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the application fails to start when required configuration
 * properties are missing or blank.
 */
class MissingConfigFailureTest {

    @Test
    void failsWhenRequiredPropertyIsBlank() {
        assertThrows(Exception.class, () -> {
            new SpringApplicationBuilder(CorePlatformApplication.class)
                    .properties(
                            "server.port=0",
                            "spring.main.web-application-type=reactive",
                            "vnova.platform.environment=",
                            "service.name=test",
                            "service.version=test")
                    .run();
        });
    }

    @Test
    void failsWhenServiceConfigIsMissing() {
        assertThrows(Exception.class, () -> {
            new SpringApplicationBuilder(CorePlatformApplication.class)
                    .properties(
                            "server.port=0",
                            "spring.main.web-application-type=reactive",
                            "spring.config.location=optional:classpath:/no-such-dir/")
                    .run();
        });
    }
}
