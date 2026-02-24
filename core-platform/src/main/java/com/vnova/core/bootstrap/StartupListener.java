package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.logging.LifecycleEvent;
import com.vnova.core.bootstrap.properties.PlatformProperties;
import com.vnova.core.config.CorePlatformProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Logs service identity and runtime context at application startup.
 * Emits a structured {@code SYSTEM_START} lifecycle event.
 *
 * <p>
 * Fires on {@link ApplicationReadyEvent} — after all beans are initialized
 * and the application is ready to serve requests. The lifecycle event is
 * tagged with {@code [LIFECYCLE]} for easy filtering in log aggregation tools.
 * </p>
 */
@Component
public class StartupListener {

    private static final Logger log = LoggerFactory.getLogger(StartupListener.class);

    private final ConfigurableEnvironment environment;
    private final PlatformProperties platformProperties;
    private final CorePlatformProperties serviceProperties;
    private final CoreStartupOrchestrator startupOrchestrator;

    public StartupListener(ConfigurableEnvironment environment,
            PlatformProperties platformProperties,
            CorePlatformProperties serviceProperties,
            CoreStartupOrchestrator startupOrchestrator) {
        this.environment = environment;
        this.platformProperties = platformProperties;
        this.serviceProperties = serviceProperties;
        this.startupOrchestrator = startupOrchestrator;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        String[] activeProfiles = environment.getActiveProfiles();
        String[] defaultProfiles = environment.getDefaultProfiles();

        log.info("==========================================================");
        log.info(" vNova Core Platform — Started Successfully");
        log.info("==========================================================");
        log.info(" Service Name      : {}", serviceProperties.getName());
        log.info(" Service Version   : {}", serviceProperties.getVersion());
        log.info(" Boot Instance ID  : {}", startupOrchestrator.getBootInstanceId());

        if (activeProfiles.length > 0) {
            log.info(" Active Profiles   : {}", String.join(", ", activeProfiles));
        } else {
            log.info(" Active Profiles   : none (using defaults: {})", String.join(", ", defaultProfiles));
        }

        log.info(" Resolved Env      : {}", platformProperties.getEnvironment());
        log.info(" Startup Duration  : {}ms", startupOrchestrator.getStartupDurationMs());
        log.info("==========================================================");

        // Structured SYSTEM_START lifecycle event — tagged for easy filtering
        log.info(
                "[LIFECYCLE] event={} | service={} | version={} | environment={} | bootInstanceId={} | durationMs={} | timestamp={}",
                LifecycleEvent.SYSTEM_START,
                serviceProperties.getName(),
                serviceProperties.getVersion(),
                platformProperties.getEnvironment(),
                startupOrchestrator.getBootInstanceId(),
                startupOrchestrator.getStartupDurationMs(),
                Instant.now());
    }
}
