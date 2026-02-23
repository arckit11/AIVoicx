package com.vnova.core.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Orchestrates controlled startup of all core platform modules in strict order.
 * Stops application startup if any module fails to initialize.
 */
@Component
public class CoreStartupOrchestrator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CoreStartupOrchestrator.class);

    private final CoreConfigurationModule coreConfigurationModule;
    private final IdentityModule identityModule;
    private final MemoryModule memoryModule;

    private final String bootInstanceId = UUID.randomUUID().toString();
    private volatile boolean systemReady = false;

    public CoreStartupOrchestrator(CoreConfigurationModule coreConfigurationModule,
            IdentityModule identityModule,
            MemoryModule memoryModule) {
        this.coreConfigurationModule = coreConfigurationModule;
        this.identityModule = identityModule;
        this.memoryModule = memoryModule;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("[BOOT] BootInstanceId={}", bootInstanceId);
        log.info("[BOOT] Starting Core Platform Initialization...");

        initializeModule("CoreConfigurationModule", coreConfigurationModule::initialize);
        initializeModule("IdentityModule", identityModule::initialize);
        initializeModule("MemoryModule", memoryModule::initialize);

        systemReady = true;
        log.info("[BOOT] Core Platform initialized successfully.");
    }

    private void initializeModule(String moduleName, Runnable initializer) {
        try {
            initializer.run();
        } catch (Exception ex) {
            log.error("[BOOT][ERROR] Module={} | Reason={}", moduleName, ex.getMessage());
            log.error("[BOOT][ERROR] Stacktrace for {} failure:", moduleName, ex);
            throw new IllegalStateException(moduleName + " initialization failed", ex);
        }
    }

    public boolean isSystemReady() {
        return systemReady;
    }

    public String getBootInstanceId() {
        return bootInstanceId;
    }
}
