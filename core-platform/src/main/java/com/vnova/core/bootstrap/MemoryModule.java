package com.vnova.core.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Structural bootstrap module for memory subsystem initialization.
 * Provides a controlled startup hook — no business logic.
 */
@Component
public class MemoryModule {

    private static final Logger log = LoggerFactory.getLogger(MemoryModule.class);

    @Value("${memory.failOnStartup:false}")
    private boolean failOnStartup;

    private boolean initialized = false;

    public void initialize() {
        log.info("[BOOT] Initializing MemoryModule...");

        if (failOnStartup) {
            log.error("[BOOT][FATAL] MemoryModule simulation: failing on startup as requested.");
            throw new RuntimeException("MemoryModule failed to initialize (Simulated)");
        }

        // Future: initialize memory stores, caching strategies, snapshot policies, etc.
        initialized = true;
        log.info("[BOOT] MemoryModule initialized successfully.");
    }

    public boolean isInitialized() {
        return initialized;
    }
}
