package com.vnova.core.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationFailedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

/**
 * Listens for {@link ApplicationFailedEvent} to provide structured logging
 * of startup failures without manual try/catch in the main class.
 */
@Component
public class BootFailureListener implements ApplicationListener<ApplicationFailedEvent> {

    private static final Logger log = LoggerFactory.getLogger(BootFailureListener.class);

    @Override
    public void onApplicationEvent(ApplicationFailedEvent event) {
        log.error("==========================================================");
        log.error(" [BOOT][FATAL] Application failed to start");
        log.error("==========================================================");
        log.error(" Reason: {}", event.getException().getMessage());
        log.error("==========================================================");

        // No System.exit() here — Spring Boot handles the exit code automatically.
    }
}
