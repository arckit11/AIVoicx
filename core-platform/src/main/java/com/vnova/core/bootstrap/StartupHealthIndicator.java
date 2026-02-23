package com.vnova.core.bootstrap;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Actuator health indicator that reports DOWN until the full startup
 * sequence completes successfully. Prevents /actuator/health from
 * returning UP before all modules are initialized.
 */
@Component
public class StartupHealthIndicator implements HealthIndicator {

    private final ReadinessService readinessService;

    public StartupHealthIndicator(ReadinessService readinessService) {
        this.readinessService = readinessService;
    }

    @Override
    public Health health() {
        if (readinessService.isReady()) {
            return Health.up().withDetail("startup", "complete").build();
        }
        return Health.down().withDetail("startup", "modules still initializing").build();
    }
}
