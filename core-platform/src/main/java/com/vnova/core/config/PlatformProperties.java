package com.vnova.core.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration properties for the Core AI Platform.
 * Bound from properties with the prefix "platform".
 */
@ConfigurationProperties(prefix = "platform")
@Validated
public class PlatformProperties {

    @NotBlank(message = "platform.environment must not be blank")
    private final String environment;

    @NotNull(message = "platform.tenantMode must not be null")
    private final boolean tenantMode;

    @NotBlank(message = "platform.jwtSecret must not be blank")
    private final String jwtSecret;

    @Min(value = 60, message = "platform.maxSessionTimeout must be at least 60")
    private final int maxSessionTimeout;

    public PlatformProperties(
            String environment,
            boolean tenantMode,
            String jwtSecret,
            @DefaultValue("60") int maxSessionTimeout) {
        this.environment = environment;
        this.tenantMode = tenantMode;
        this.jwtSecret = jwtSecret;
        this.maxSessionTimeout = maxSessionTimeout;
    }

    public String getEnvironment() {
        return environment;
    }

    public boolean isTenantMode() {
        return tenantMode;
    }

    public String getJwtSecret() {
        return jwtSecret;
    }

    public int getMaxSessionTimeout() {
        return maxSessionTimeout;
    }
}
