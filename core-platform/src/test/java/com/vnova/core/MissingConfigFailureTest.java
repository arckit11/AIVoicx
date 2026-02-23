package com.vnova.core;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the application fails to start when required configuration
 * properties are missing or blank.
 * </p>
 *
 * <p>
 * When {@code vnova.platform.environment} is blank, the {@code @Validated}
 * {@code PlatformProperties} bean should cause a startup failure.
 * </p>
 */
class MissingConfigFailureTest {

    @Test
    void failsWhenRequiredPropertyIsBlank() {
        // Launch the real app but override vnova.platform.environment to blank.
        // The @NotBlank validation on PlatformProperties should reject this.
        Exception ex = assertThrows(Exception.class, () -> {
            SpringApplication app = new SpringApplication(CorePlatformApplication.class);
            app.setDefaultProperties(java.util.Map.of(
                    "server.port", "0",
                    "spring.main.web-application-type", "reactive",
                    "vnova.platform.environment", ""));
            app.run("--vnova.platform.environment=");
        });
        assertNotNull(ex, "Application should fail when vnova.platform.environment is blank");
    }
}
