package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.properties.PlatformProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.stereotype.Component;

/**
 * Logs active profile and resolved environment at application startup.
 *
 * <p>
 * Fires on {@link ApplicationReadyEvent} — after all beans are initialized
 * and the application is ready to serve requests.
 * </p>
 */
@Component
public class StartupListener {

    private static final Logger log = LoggerFactory.getLogger(StartupListener.class);

    private final ConfigurableEnvironment environment;
    private final PlatformProperties platformProperties;

    public StartupListener(ConfigurableEnvironment environment, PlatformProperties platformProperties) {
        this.environment = environment;
        this.platformProperties = platformProperties;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        String[] activeProfiles = environment.getActiveProfiles();
        String[] defaultProfiles = environment.getDefaultProfiles();

        log.info("==========================================================");
        log.info(" vNova Core Platform — Started Successfully");
        log.info("==========================================================");

        if (activeProfiles.length > 0) {
            log.info(" Active Profiles   : {}", String.join(", ", activeProfiles));
        } else {
            log.info(" Active Profiles   : none (using defaults: {})", String.join(", ", defaultProfiles));
        }

        log.info(" Resolved Env      : {}", platformProperties.getEnvironment());
        log.info("==========================================================");
    }
}
