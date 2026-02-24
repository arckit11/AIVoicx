package com.vnova.core.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Fail-fast configuration properties for the core-platform service.
 * If {@code service.name} or {@code service.version} is missing or blank,
 * the application will refuse to start.
 */
@ConfigurationProperties(prefix = "service")
@Validated
public class CorePlatformProperties {

    @NotBlank(message = "service.name must not be blank")
    private String name;

    @NotBlank(message = "service.version must not be blank")
    private String version;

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
