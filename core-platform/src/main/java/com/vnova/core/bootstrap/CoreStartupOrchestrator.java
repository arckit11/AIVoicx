package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.logging.LogContext;
import com.vnova.core.bootstrap.properties.PlatformProperties;
import com.vnova.core.config.CorePlatformProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Orchestrates controlled startup of all core platform modules in strict order.
 * Stops application startup if any module fails to initialize.
 *
 * <p>
 * Sets boot-level MDC context (service name, version, environment, boot
 * instance ID) so that all subsequent log lines carry structured identity
 * metadata. Tracks startup duration for lifecycle logging.
 * </p>
 */
@Component
public class CoreStartupOrchestrator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CoreStartupOrchestrator.class);

    private final CoreConfigurationModule coreConfigurationModule;
    private final IdentityModule identityModule;
    private final MemoryModule memoryModule;
    private final CorePlatformProperties serviceProperties;
    private final PlatformProperties platformProperties;

    private final String bootInstanceId = UUID.randomUUID().toString();
    private volatile boolean systemReady = false;
    private volatile Instant startTime;
    private volatile long startupDurationMs = -1;

    public CoreStartupOrchestrator(CoreConfigurationModule coreConfigurationModule,
            IdentityModule identityModule,
            MemoryModule memoryModule,
            CorePlatformProperties serviceProperties,
            PlatformProperties platformProperties) {
        this.coreConfigurationModule = coreConfigurationModule;
        this.identityModule = identityModule;
        this.memoryModule = memoryModule;
        this.serviceProperties = serviceProperties;
        this.platformProperties = platformProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        startTime = Instant.now();

        // Set boot-level MDC context so all subsequent logs carry identity metadata
        LogContext.setBootContext(
                bootInstanceId,
                serviceProperties.getName(),
                serviceProperties.getVersion(),
                String.valueOf(platformProperties.getEnvironment()));

        log.info("[BOOT] BootInstanceId={}", bootInstanceId);
        log.info("[BOOT] Starting Core Platform Initialization...");

        initializeModule("CoreConfigurationModule", coreConfigurationModule::initialize);
        initializeModule("IdentityModule", identityModule::initialize);
        initializeModule("MemoryModule", memoryModule::initialize);

        systemReady = true;
        startupDurationMs = Duration.between(startTime, Instant.now()).toMillis();
        log.info("[BOOT] Core Platform initialized successfully in {}ms.", startupDurationMs);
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

    public Instant getStartTime() {
        return startTime;
    }

    public long getStartupDurationMs() {
        return startupDurationMs;
    }
}
