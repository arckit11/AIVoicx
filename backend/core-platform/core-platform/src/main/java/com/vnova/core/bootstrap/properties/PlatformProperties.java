package com.vnova.core.bootstrap.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Platform-level configuration properties.
 *
 * <p>
 * Bound from {@code vnova.platform.*} in application configuration.
 * Provides the runtime environment designation used in version info
 * and observability metadata.
 * </p>
 */
@Component
@ConfigurationProperties(prefix = "vnova.platform")
public class PlatformProperties {

    private Environment environment = Environment.DEV;

    @jakarta.validation.constraints.NotNull
    private Boolean tenantMode;

    private Integer maxSessionTimeout;

    public enum Environment {
        DEV, STAGING, PROD
    }

    public Environment getEnvironment() {
        return environment;
    }

    public void setEnvironment(Environment environment) {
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
