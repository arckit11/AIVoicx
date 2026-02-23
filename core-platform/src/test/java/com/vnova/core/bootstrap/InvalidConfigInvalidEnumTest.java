package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.properties.PlatformProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
 * when {@code vnova.platform.environment} contains an invalid value
 * that cannot be mapped to {@link EnvironmentType}.
 *
 * <p>
 * This test boots a real Spring context (excluding DB/JPA auto-config)
 * and verifies that Spring Boot's built-in enum binder rejects values
 * that don't match any {@link EnvironmentType} constant.
 * </p>
 *
 * <h3>Regression guards</h3>
 * <ul>
 * <li>Replacing {@code EnvironmentType} with {@code String} → this test
 * fails</li>
 * <li>Adding a custom lenient converter → this test fails</li>
 * <li>Adding mapping logic that accepts unknown values → this test fails</li>
 * </ul>
 */
class InvalidConfigInvalidEnumTest {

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

    @ParameterizedTest(name = "rejected value: \"{0}\"")
    @ValueSource(strings = { "banana", "production", "prodd", "PRODD", "Development", "test" })
    void invalidEnumValuePreventsContextStartup(String invalidValue) {
        var builder = new SpringApplicationBuilder(MinimalConfig.class)
                .properties(
                        "spring.profiles.active=",
                        "spring.config.location=classpath:/application.yml",
                        "vnova.platform.environment=" + invalidValue);

        BeanCreationException ex = assertThrows(
                BeanCreationException.class,
                () -> builder.run(),
                "Context must fail for invalid environment value: " + invalidValue);

        // Walk the full exception chain
        String fullMessage = collectExceptionChain(ex);

        // Verify the error references the property path
        assertTrue(
                fullMessage.contains("vnova.platform.environment"),
                "Error must reference 'vnova.platform.environment'. Got: " + fullMessage);

        // Verify the invalid value appears in the error
        assertTrue(
                fullMessage.toLowerCase().contains(invalidValue.toLowerCase()),
                "Error must contain the rejected value '" + invalidValue + "'. Got: " + fullMessage);
    }

    @Test
    void failureMessageContainsEnumTypeName() {
        var builder = new SpringApplicationBuilder(MinimalConfig.class)
                .properties(
                        "spring.profiles.active=",
                        "spring.config.location=classpath:/application.yml",
                        "vnova.platform.environment=banana");

        BeanCreationException ex = assertThrows(
                BeanCreationException.class,
                () -> builder.run());

        String fullMessage = collectExceptionChain(ex);

        // Verify the error mentions the enum type
        assertTrue(
                fullMessage.contains("EnvironmentType"),
                "Error must reference EnvironmentType enum. Got: " + fullMessage);

        // Verify it says "No enum constant"
        assertTrue(
                fullMessage.contains("No enum constant"),
                "Error must contain 'No enum constant'. Got: " + fullMessage);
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
