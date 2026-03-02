package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.properties.PlatformProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests verifying environment variable and property override
 * behavior.
 * Proves that external overrides take precedence over YAML values and that
 * invalid overrides trigger fail-fast validation.
 */
@SpringBootTest(classes = OverrideEnvironmentBindingTest.TestConfig.class)
@ActiveProfiles("dev")
@TestPropertySource(properties = {
        "vnova.platform.environment=prod",
        "vnova.platform.tenant-mode=false",
        "vnova.platform.max-session-timeout=60"
})
class OverrideEnvironmentBindingTest {

    @Autowired
    private PlatformProperties platformProperties;

    /**
     * Minimal test configuration to isolate binding logic.
     */
    @Configuration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class
    })
    @EnableConfigurationProperties(PlatformProperties.class)
    static class TestConfig {
    }

    /**
     * Section 2: Test Valid Override.
     * Confirms that @TestPropertySource (simulating an environment override)
     * takes precedence over the value in application-dev.yml.
     */
    @Test
    void overrideViaTestPropertySource_resolvesCorrectly() {
        // application-dev.yml defines environment=dev.
        // @TestPropertySource defines environment=prod.
        // Outcome: environment must be PROD.
        assertThat(platformProperties.getEnvironment())
                .isEqualTo(EnvironmentType.PROD);
    }

    /**
     * Section 3: Test Invalid Override.
     * Uses ApplicationContextRunner to prove that an invalid override
     * triggers binding failure during context startup.
     */
    @Test
    void invalidOverride_failsContextLoad() {
        new ApplicationContextRunner()
                .withUserConfiguration(TestConfig.class)
                .withPropertyValues(
                        "vnova.platform.environment=banana",
                        "vnova.platform.tenant-mode=false",
                        "vnova.platform.max-session-timeout=60")
                .run(context -> {
                    assertThat(context).hasFailed();
                    Throwable failure = context.getStartupFailure();

                    String fullMessage = collectExceptionChain(failure);

                    // Regression Protection: Verify exception identifies property and value
                    assertThat(fullMessage)
                            .containsIgnoringCase("vnova.platform.environment")
                            .containsIgnoringCase("banana");
                });
    }

    /**
     * Collects all messages from the exception chain into a single string.
     */
    private static String collectExceptionChain(Throwable throwable) {
        StringBuilder sb = new StringBuilder();
        Throwable current = throwable;
        while (current != null) {
            if (current.getMessage() != null) {
                sb.append(current.getMessage()).append(" | ");
            }
            current = current.getCause();
        }
        return sb.toString();
    }

    /**
     * Section 4: Regression Protection.
     * Verifies that the binding logic is type-safe and case-insensitive.
     */
    @Test
    void caseInsensitiveOverride_worksCorrectly() {
        new ApplicationContextRunner()
                .withUserConfiguration(TestConfig.class)
                .withPropertyValues(
                        "vnova.platform.environment=Staging",
                        "vnova.platform.tenant-mode=false",
                        "vnova.platform.max-session-timeout=60")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    PlatformProperties props = context.getBean(PlatformProperties.class);
                    assertThat(props.getEnvironment()).isEqualTo(EnvironmentType.STAGING);
                });
    }
}
