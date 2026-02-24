package com.vnova.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Configuration properties for session management.
 * Controls the time-to-live (TTL) and background cleanup frequency.
 */
@Configuration
@ConfigurationProperties(prefix = "vnova.session")
public class SessionProperties {

    /**
     * Duration after which a session is considered expired due to inactivity.
     * Calculated based on lastActiveAt.
     */
    private Duration ttl = Duration.ofMinutes(30);

    /**
     * How often the background cleanup task should run.
     */
    private Duration cleanupRate = Duration.ofMinutes(5);

    public Duration getTtl() {
        return ttl;
    }

    public void setTtl(Duration ttl) {
        this.ttl = ttl;
    }

    public Duration getCleanupRate() {
        return cleanupRate;
    }

    public void setCleanupRate(Duration cleanupRate) {
        this.cleanupRate = cleanupRate;
    }
}
