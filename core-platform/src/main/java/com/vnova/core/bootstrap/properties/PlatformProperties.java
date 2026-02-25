package com.vnova.core.bootstrap.properties;

import com.vnova.core.bootstrap.EnvironmentType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Strongly-typed binding for the {@code vnova.platform} configuration
 * namespace.
 */
@ConfigurationProperties(prefix = "vnova.platform")
@Validated
public class PlatformProperties {

    @NotNull(message = "vnova.platform.environment must be set to one of: local, dev, staging, prod")
    private EnvironmentType environment;

    @NotNull(message = "vnova.platform.tenant-mode must not be null")
    private Boolean tenantMode;

    @NotNull(message = "vnova.platform.max-session-timeout must be provided")
    @Min(value = 60, message = "vnova.platform.max-session-timeout must be at least 60 seconds")
    private Integer maxSessionTimeout;

    public EnvironmentType getEnvironment() {
        return environment;
    }

    public void setEnvironment(EnvironmentType environment) {
        this.environment = environment;
    }

    public Boolean getTenantMode() {
        return tenantMode;
    }

    public void setTenantMode(Boolean tenantMode) {
        this.tenantMode = tenantMode;
    }

    public Integer getMaxSessionTimeout() {
        return maxSessionTimeout;
    }

    public void setMaxSessionTimeout(Integer maxSessionTimeout) {
        this.maxSessionTimeout = maxSessionTimeout;
    }
}
