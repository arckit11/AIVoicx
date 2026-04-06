package com.vnova.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Core platform identity configuration.
 *
 * <p>
 * Bound from {@code vnova.core.*} in application configuration.
 * Provides the service name and version used by {@code VersionService}.
 * </p>
 */
@Component
@ConfigurationProperties(prefix = "vnova.core")
public class CorePlatformProperties {

    /** The logical service name (e.g. "core-platform"). */
    private String name = "core-platform";

    /** The declared API / release version. */
    private String version = "1.0.0-SNAPSHOT";

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }
}
