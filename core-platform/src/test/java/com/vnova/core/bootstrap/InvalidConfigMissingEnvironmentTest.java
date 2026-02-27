package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.properties.PlatformProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Negative integration test proving the Spring context fails to load
 * when {@code vnova.platform.environment} is missing.
 *
 * <p>
 * This test boots a real Spring context (excluding DB/JPA auto-config)
 * and verifies that the {@code @NotNull} constraint on
 * {@link PlatformProperties#getEnvironment()} produces a
 * {@link BeanCreationException} <b>before</b> the application becomes ready.
 * </p>
 *
 * <h3>Why not {@code @SpringBootTest}?</h3>
 * <p>
 * {@code @SpringBootTest} creates the context during the test lifecycle —
 * if it fails, the test framework throws an opaque error rather than
 * allowing {@code assertThrows} to catch it. Using
 * {@link SpringApplicationBuilder} gives full control over the startup
 * and lets us assert on the exact exception type and message.
 * </p>
 *
 * <h3>Regression guards</h3>
 * <ul>
 * <li>Removing {@code @NotNull} from {@code PlatformProperties.environment} →
 * this test fails</li>
 * <li>Adding a Java-level default to the field → this test fails</li>
 * <li>Reintroducing a YAML fallback default → this test fails</li>
 * </ul>
 */
class InvalidConfigMissingEnvironmentTest {

    /**
     * Minimal configuration that enables only property binding and
     * validation — no database, no JPA, no external services.
     */
    @Configuration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class
    })
    @EnableConfigurationProperties(PlatformProperties.class)
    static class MinimalConfig {
    }

    @Test
    void contextFailsWhenEnvironmentPropertyIsMissing() {
        // Boot with an empty profile so no profile-specific YAML sets the value,
        // and point config location to the base application.yml only (which has
        // no vnova.platform.environment defined).
        var builder = new SpringApplicationBuilder(MinimalConfig.class)
                .properties(
                        "spring.profiles.active=",
                        "spring.config.location=classpath:/application.yml");

        BeanCreationException ex = assertThrows(
                BeanCreationException.class,
                () -> builder.run(),
                "Context must fail when vnova.platform.environment is not provided");

        // Walk the full exception chain to capture all messages
        String fullMessage = collectExceptionChain(ex);

        // Verify the error references the exact property path
        assertTrue(
                fullMessage.contains("vnova.platform.environment"),
                "Error must reference 'vnova.platform.environment'. Got: " + fullMessage);

        // Verify the @NotNull validation message appears
        assertTrue(
                fullMessage.contains("must be set to one of: local, dev, staging, prod")
                        || fullMessage.contains("must not be null"),
                "Error must contain the @NotNull validation message. Got: " + fullMessage);
    }

    @Test
    void startupListenerNeverFires() {
        // This test confirms the failure happens during bean creation,
        // which is before ApplicationReadyEvent. If StartupListener ran,
        // we'd see "Started Successfully" in the logs — but since the
        // context never reaches the ready state, it cannot fire.
        //
        // We verify this indirectly: if assertThrows succeeds, the context
        // never became ready, so ApplicationReadyEvent was never published.
        var builder = new SpringApplicationBuilder(MinimalConfig.class)
                .properties(
                        "spring.profiles.active=",
                        "spring.config.location=classpath:/application.yml");

        assertThrows(
                BeanCreationException.class,
                () -> builder.run(),
                "Context must fail before ApplicationReadyEvent");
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
}
