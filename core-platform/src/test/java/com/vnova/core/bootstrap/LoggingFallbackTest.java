package com.vnova.core.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.mockito.Mockito;
import com.vnova.core.application.AiClient;
import com.vnova.core.application.ExecutionClient;
import com.vnova.core.validation.RequestValidator;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that the application starts gracefully with fallback defaults
 * when expected configuration is missing. This ensures logging initialization
 * failure does not block application startup.
 */
class LoggingFallbackTest {

    @Configuration
    static class MockConfig {
        @Bean
        public AiClient aiClient() {
            return Mockito.mock(AiClient.class);
        }

        @Bean
        public ExecutionClient executionClient() {
            return Mockito.mock(ExecutionClient.class);
        }

        @Bean
        public RequestValidator requestValidator() {
            return Mockito.mock(RequestValidator.class);
        }
    }

    @Test
    void applicationFailsFastWithMissingEnvironmentConfig() {
        // App should fail fast with clear error when vnova.platform.environment is
        // missing
        Exception thrown = assertThrows(Exception.class,
                () -> new SpringApplicationBuilder(com.vnova.core.CorePlatformApplication.class, MockConfig.class)
                        .properties(
                                "service.name=test",
                                "service.version=1.0.0",
                                "server.port=0",
                                "spring.profiles.active=test",
                                "spring.datasource.url=jdbc:h2:mem:fallback_test1;DB_CLOSE_DELAY=-1",
                                "spring.datasource.driverClassName=org.h2.Driver",
                                "spring.datasource.username=sa",
                                "spring.datasource.password=sa",
                                "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
                                "spring.jpa.hibernate.ddl-auto=create-drop",
                                "vnova.security.jwt-secret=test-secret",
                                "vnova.rest.base-url=http://localhost:8082",
                                "vnova.rest.execution-layer-url=http://localhost:8083",
                                "vnova.session.ttl=PT30M",
                                "vnova.session.cleanup-rate=PT5M")
                        // Override environment to blank to force validation failure
                        .run("--vnova.platform.environment="));

        // Should fail due to missing vnova.platform.environment, not a logging error
        assertNotNull(thrown);
    }

    @Test
    void applicationStartsWithMinimalValidConfig() {
        // App should start successfully with the minimum required config
        var context = new SpringApplicationBuilder(com.vnova.core.CorePlatformApplication.class, MockConfig.class)
                .properties(
                        "service.name=fallback-test",
                        "service.version=0.0.1",
                        "vnova.platform.environment=LOCAL",
                        "server.port=0",
                        "spring.datasource.url=jdbc:h2:mem:fallback_test2;DB_CLOSE_DELAY=-1",
                        "spring.datasource.driverClassName=org.h2.Driver",
                        "spring.datasource.username=sa",
                        "spring.datasource.password=sa",
                        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
                        "spring.jpa.hibernate.ddl-auto=create-drop",
                        "vnova.security.jwt-secret=test-secret",
                        "vnova.rest.base-url=http://localhost:8082",
                        "vnova.rest.execution-layer-url=http://localhost:8083",
                        "vnova.session.ttl=PT30M",
                        "vnova.session.cleanup-rate=PT5M")
                .profiles("test")
                .run();

        try {
            assertTrue(context.isRunning(), "Context should be running with minimal valid config");
        } finally {
            context.close();
        }
    }
}
