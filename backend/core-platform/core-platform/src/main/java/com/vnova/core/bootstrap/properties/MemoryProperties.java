package com.vnova.core.bootstrap.properties;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Strongly-typed binding for the {@code vnova.memory} configuration namespace.
 */
@ConfigurationProperties(prefix = "vnova.memory")
@Validated
public class MemoryProperties {

    /**
     * Simulation flag to trigger startup failure in the MemoryModule.
     * Must be explicitly defined (no default).
     */
    @NotNull(message = "vnova.memory.fail-on-startup must be defined (true/false)")
    private Boolean failOnStartup;

    public Boolean getFailOnStartup() {
        return failOnStartup;
    }

    public void setFailOnStartup(Boolean failOnStartup) {
        this.failOnStartup = failOnStartup;
    }
}
