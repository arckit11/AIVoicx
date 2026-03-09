package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.properties.DatabaseProperties;
import com.vnova.core.bootstrap.properties.SecurityProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression protection for secret configuration safety.
 * Proves that missing secrets cause a hard failure during startup.
 */
class SecretFailFastIntegrationTest {

    @Configuration
    @EnableConfigurationProperties({ SecurityProperties.class, DatabaseProperties.class })
    static class TestConfig {
    }

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class);

    @Test
    void missingJwtSecret_preventsStartup() {
        contextRunner
                .withPropertyValues(
                        "vnova.platform.environment=local",
                        "vnova.platform.tenant-mode=false",
                        "vnova.platform.max-session-timeout=60",
                        "spring.datasource.password=placeholder"
                // vnova.security.jwt-secret is missing
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasStackTraceContaining("vnova.security.jwt-secret must be provided");
                });
    }

    @Test
    void missingDbPassword_preventsStartup() {
        contextRunner
                .withPropertyValues(
                        "vnova.platform.environment=local",
                        "vnova.platform.tenant-mode=false",
                        "vnova.platform.max-session-timeout=60",
                        "vnova.security.jwt-secret=secret123"
                // spring.datasource.password is missing
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasStackTraceContaining("spring.datasource.password must not be blank");
                });
    }

    @Test
    void secretValue_isMaskedInLoggableToString() {
        // PROOF OF POLICY: toString() must mask secrets to prevent leakage in logs

        SecurityProperties securityProps = new SecurityProperties();
        securityProps.setJwtSecret("highly-sensitive-top-secret-key");

        String loggableString = securityProps.toString();
        assertFalse(loggableString.contains("highly-sensitive"), "Secret leaked in toString()");
        assertTrue(loggableString.contains("******"), "Secret not masked in toString()");

        DatabaseProperties dbProps = new DatabaseProperties();
        dbProps.setPassword("p4ssw0rd!");
        assertFalse(dbProps.toString().contains("p4ssw0rd"), "DB password leaked in toString()");
        assertTrue(dbProps.toString().contains("******"), "DB password not masked in toString()");
    }
}
