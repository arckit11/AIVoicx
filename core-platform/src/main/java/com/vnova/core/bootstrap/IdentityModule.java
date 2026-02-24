package com.vnova.core.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Structural bootstrap module for identity and authentication initialization.
 * Provides a controlled startup hook — no business logic.
 */
@Component
public class IdentityModule {

    private static final Logger log = LoggerFactory.getLogger(IdentityModule.class);
    private boolean initialized = false;

    public void initialize() {
        log.info("[BOOT] Initializing IdentityModule...");
        // Future: configure identity providers, token validation, tenant resolution,
        // etc.
        initialized = true;
        log.info("[BOOT] IdentityModule initialized successfully.");
    }

    public boolean isInitialized() {
        return initialized;
    }
}
