package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.EnvironmentType;
import com.vnova.core.bootstrap.properties.PlatformProperties;
import com.vnova.core.config.CorePlatformProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Integration test verifying that the {@code dev} profile correctly binds
 * {@code vnova.platform.environment} via {@link PlatformProperties}.
 *
 * <p>
 * Uses a minimal test configuration that only scans the bootstrap package,
 * avoiding database and business service dependencies.
 * </p>
 */
@SpringBootTest(classes = ProfileIsolationDevTest.TestConfig.class, properties = {
        "service.name=test-platform",
        "service.version=0.0.1-test"
})
@ActiveProfiles("dev")
class ProfileIsolationDevTest {

    @Configuration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class
    })
    @ComponentScan(basePackages = "com.vnova.core.bootstrap")
    @EnableConfigurationProperties({ PlatformProperties.class, CorePlatformProperties.class })
    static class TestConfig {
    }

    @Autowired
    private PlatformProperties platformProperties;

    @Test
    void contextLoads() {
        assertNotNull(platformProperties, "PlatformProperties should be injected by Spring context");
    }

    @Test
    void devProfileBindsCorrectEnvironment() {
        assertEquals(EnvironmentType.DEV, platformProperties.getEnvironment(),
                "vnova.platform.environment must equal 'dev' when dev profile is active");
    }
}
