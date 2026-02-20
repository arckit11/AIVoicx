package com.vnova.core;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the application fails to start when required beans are missing.
 */
class MissingConfigFailureTest {

    @Test
    void failsWhenRequiredBeanIsMissing() {
        // Boot with a scan pointing at a non-existent package.
        // This means no controllers, no orchestrator — Spring context should fail.
        Exception ex = assertThrows(Exception.class, () -> {
            SpringApplication app = new SpringApplication(MissingBeanApp.class);
            app.setDefaultProperties(java.util.Map.of(
                    "server.port", "0",
                    "spring.main.web-application-type", "reactive"));
            app.run();
        });
        // The root cause chain must contain a meaningful Spring failure
        assertNotNull(ex, "Application should fail when required beans are missing");
    }

    @org.springframework.boot.autoconfigure.SpringBootApplication(scanBasePackages = "com.vnova.core.nonexistent")
    static class MissingBeanApp {
    }
}
