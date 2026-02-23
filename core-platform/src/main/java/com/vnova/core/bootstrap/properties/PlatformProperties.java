package com.vnova.core.bootstrap.properties;

import com.vnova.core.bootstrap.EnvironmentType;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Strongly-typed binding for the {@code vnova.platform} configuration
 * namespace.
 *
 * <p>
 * Bound properties are validated at application startup — the application
 * will fail fast if required values are missing or invalid.
 * </p>
 *
 * <p>
 * The {@code environment} field is typed as {@link EnvironmentType}, ensuring
 * only {@code local}, {@code dev}, {@code staging}, or {@code prod} are
 * accepted. Any other value causes a binding failure at startup.
 * </p>
 *
 * <p>
 * Profile files set {@code vnova.platform.environment} to match the
 * active Spring profile (local, dev, staging, prod).
 * </p>
 */
@ConfigurationProperties(prefix = "vnova.platform")
@Validated
public class PlatformProperties {

    /**
     * The runtime environment identifier.
     * Must be one of: {@code local}, {@code dev}, {@code staging}, {@code prod}.
     *
     * <p>
     * Bound from YAML via case-insensitive enum conversion.
     * A {@code null} value (missing property) or an invalid value
     * (e.g. {@code "prodd"}) will cause a startup failure.
     * </p>
     */
    @NotNull(message = "vnova.platform.environment must be set to one of: local, dev, staging, prod")
    private EnvironmentType environment;

    public EnvironmentType getEnvironment() {
        return environment;
    }

    public void setEnvironment(EnvironmentType environment) {
        this.environment = environment;
    }
}
