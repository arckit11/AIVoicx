package com.vnova.core.bootstrap.properties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Strongly-typed binding for the {@code vnova.platform} configuration
 * namespace.
 *
 * <p>
 * Bound properties are validated at application startup — the application
 * will fail fast if required values are missing or blank.
 * </p>
 *
 * <p>
 * Profile files override {@code vnova.platform.environment} to match the
 * active Spring profile (local, dev, staging, prod).
 * </p>
 */
@ConfigurationProperties(prefix = "vnova.platform")
@Validated
public class PlatformProperties {

    /**
     * The runtime environment identifier (e.g. local, dev, staging, prod).
     * Defaults to {@code ${SPRING_PROFILES_ACTIVE:local}} in application.yml.
     */
    @NotBlank(message = "vnova.platform.environment must not be blank")
    private String environment;

    public String getEnvironment() {
        return environment;
    }

    public void setEnvironment(String environment) {
        this.environment = environment;
    }
}
