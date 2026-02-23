package com.vnova.core.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Structural bootstrap module for core configuration initialization.
 * Provides a controlled startup hook — no business logic.
 */
@Component
public class CoreConfigurationModule {

    private static final Logger log = LoggerFactory.getLogger(CoreConfigurationModule.class);
    private boolean initialized = false;

    public void initialize() {
        log.info("[BOOT] Initializing CoreConfigurationModule...");
        // Future: load configuration sources, feature flags, tenant defaults, etc.
        initialized = true;
        log.info("[BOOT] CoreConfigurationModule initialized successfully.");
    }

    public boolean isInitialized() {
        return initialized;
    }
}
