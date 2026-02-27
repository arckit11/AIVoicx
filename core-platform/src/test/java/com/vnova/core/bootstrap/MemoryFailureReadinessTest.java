package com.vnova.core.bootstrap;

import com.vnova.core.config.CorePlatformProperties;
import com.vnova.core.bootstrap.properties.PlatformProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that the application fails to initialize when MemoryModule
 * simulation flag is enabled.
 */
class MemoryFailureReadinessTest {

    @Configuration
    @EnableAutoConfiguration
    @ComponentScan(basePackages = "com.vnova.core.bootstrap", excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = ProfileGuard.class))
    @EnableConfigurationProperties({ PlatformProperties.class, CorePlatformProperties.class })
    static class TestConfig {
    }

    @Test
    void applicationShouldFailFastWhenMemoryModuleFails() {
        assertThrows(Exception.class, () -> {
            new SpringApplicationBuilder(TestConfig.class)
                    .properties(
                            "service.name=test-platform",
                            "service.version=0.0.1-test",
                            "vnova.platform.environment=test",
                            "memory.failOnStartup=true",
                            "server.port=0",
                            "spring.main.web-application-type=reactive",
                            "spring.profiles.active=local")
                    .run();
        }, "Application should throw an exception when MemoryModule fails to initialize");
    }

    @Test
    void applicationShouldBeReadyWhenSimulationIsDisabled() {
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(TestConfig.class)
                .properties(
                        "service.name=test-platform",
                        "service.version=0.0.1-test",
                        "vnova.platform.environment=test",
                        "memory.failOnStartup=false",
                        "server.port=0",
                        "spring.main.web-application-type=reactive",
                        "spring.profiles.active=local")
                .run()) {

            CoreStartupOrchestrator orchestrator = context.getBean(CoreStartupOrchestrator.class);
            MemoryModule memoryModule = context.getBean(MemoryModule.class);
            ReadinessService readinessService = context.getBean(ReadinessService.class);

            assertTrue(memoryModule.isInitialized(), "MemoryModule should be initialized");
            assertTrue(orchestrator.isSystemReady(), "Orchestrator should be ready");
            assertTrue(readinessService.isReady(), "ReadinessService should report ready");
        }
    }
}
