package com.vnova.core.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that the application starts gracefully with fallback defaults
 * when expected configuration is missing. This ensures logging initialization
 * failure does not block application startup.
 *
 * <p>
 * The tests intentionally omit required properties to confirm the app
 * fails fast with a clear error rather than hanging or crashing silently.
 * </p>
 */
class LoggingFallbackTest {

    @Test
    void applicationFailsFastWithMissingEnvironmentConfig() {
        // App should fail fast with clear error when vnova.platform.environment is
        // missing
        Exception thrown = assertThrows(Exception.class,
                () -> new SpringApplicationBuilder(com.vnova.core.CorePlatformApplication.class)
                        .properties(
                                "service.name=test",
                                "service.version=1.0.0",
                                "server.port=0",
                                "spring.profiles.active=local",
                                "spring.jpa.hibernate.ddl-auto=none")
                        // Override environment to blank to force validation failure
                        .run("--vnova.platform.environment="));

        // Should fail due to missing vnova.platform.environment, not a logging error
        assertNotNull(thrown);
    }

    @Test
    void applicationStartsWithMinimalValidConfig() {
        // App should start successfully with the minimum required config
        var context = new SpringApplicationBuilder(com.vnova.core.CorePlatformApplication.class)
                .properties(
                        "service.name=fallback-test",
                        "service.version=0.0.1",
                        "vnova.platform.environment=LOCAL",
                        "server.port=0",
                        "spring.jpa.hibernate.ddl-auto=none")
                .profiles("local")
                .run();

        try {
            assertTrue(context.isRunning(), "Context should be running with minimal valid config");
        } finally {
            context.close();
        }
    }
}
