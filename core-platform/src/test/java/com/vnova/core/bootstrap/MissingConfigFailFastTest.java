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
 * Integration test proving the application fails to start when required
 * configuration is missing.
 *
 * <p>
 * Unlike {@link PlatformPropertiesValidationTest} (which uses the raw
 * {@code Binder} API), this test boots a real Spring context to confirm
 * that the {@code @Validated} + {@code @NotNull} annotations produce a
 * {@link BeanCreationException} <b>before</b> the application becomes
 * ready.
 * </p>
 */
class MissingConfigFailFastTest {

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
    void missingEnvironmentPreventsStartup() {
        // Boot a context with NO profile active and NO vnova.platform.environment set.
        // The @NotNull constraint on PlatformProperties.environment must cause
        // a BeanCreationException, preventing the app from starting.
        var builder = new SpringApplicationBuilder(MinimalConfig.class)
                .properties(
                        // Override to ensure no profile YAML injects the value
                        "spring.profiles.active=",
                        "spring.config.location=classpath:/application.yml");

        BeanCreationException ex = assertThrows(BeanCreationException.class,
                () -> builder.run(),
                "Application must fail to start when vnova.platform.environment is missing");

        // Verify the root cause message mentions our custom validation message
        String fullMessage = getRootCauseMessage(ex);
        assertTrue(
                fullMessage.contains("vnova.platform.environment"),
                "Failure message must mention the property path. Got: " + fullMessage);
    }

    @Test
    void invalidEnvironmentPreventsStartup() {
        // Boot a context with an invalid (non-enum) environment value.
        var builder = new SpringApplicationBuilder(MinimalConfig.class)
                .properties(
                        "spring.profiles.active=",
                        "spring.config.location=classpath:/application.yml",
                        "vnova.platform.environment=banana");

        assertThrows(BeanCreationException.class,
                () -> builder.run(),
                "Application must fail to start when vnova.platform.environment is invalid");
    }

    /**
     * Walk the exception chain to find the deepest cause message.
     */
    private static String getRootCauseMessage(Throwable throwable) {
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
