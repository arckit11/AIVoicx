package com.vnova.core.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Orchestrates the core platform startup sequence.
 *
 * <p>
 * Runs after the Spring context is fully initialized. Tracks system
 * readiness so that {@link ReadinessGatedFilter} can reject traffic
 * until all modules have completed initialization.
 * </p>
 */
@Component
public class CoreStartupOrchestrator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CoreStartupOrchestrator.class);

    private final AtomicBoolean systemReady = new AtomicBoolean(false);
    private final String bootInstanceId = UUID.randomUUID().toString();

    @Override
    public void run(ApplicationArguments args) {
        log.info("[STARTUP] Core platform startup sequence beginning. bootInstanceId={}", bootInstanceId);
        // Module initialization steps would go here
        systemReady.set(true);
        log.info("[STARTUP] Core platform is READY. bootInstanceId={}", bootInstanceId);
    }

    /**
     * Returns {@code true} once the startup sequence has completed.
     */
    public boolean isSystemReady() {
        return systemReady.get();
    }

    /**
     * Returns a unique identifier for this boot cycle.
     */
    public String getBootInstanceId() {
        return bootInstanceId;
    }
}
