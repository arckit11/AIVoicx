package com.vnova.core.bootstrap;

import org.springframework.stereotype.Component;

/**
 * Tracks whether the platform has completed its startup sequence
 * and is ready to serve traffic.
 */
@Component
public class ReadinessService {

    private final CoreStartupOrchestrator orchestrator;

    public ReadinessService(CoreStartupOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    /**
     * Returns {@code true} when the platform is fully initialized and ready.
     */
    public boolean isReady() {
        return orchestrator.isSystemReady();
    }
}
