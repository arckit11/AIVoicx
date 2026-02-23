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

    private final CoreStartupOrchestrator startupOrchestrator;

    public StartupHealthIndicator(CoreStartupOrchestrator startupOrchestrator) {
        this.startupOrchestrator = startupOrchestrator;
    }

    @Override
    public Health health() {
        if (startupOrchestrator.isSystemReady()) {
            return Health.up().withDetail("startup", "complete").build();
        }
        return Health.down().withDetail("startup", "modules still initializing").build();
    }
}
