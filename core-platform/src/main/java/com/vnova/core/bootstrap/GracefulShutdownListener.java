package com.vnova.core.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Listens for application shutdown and logs a structured message.
 */
@Component
public class GracefulShutdownListener {

    private static final Logger log = LoggerFactory.getLogger(GracefulShutdownListener.class);

    @Value("${spring.application.name:core-platform}")
    private String serviceName;

    @Value("${app.version:1.0.0-SNAPSHOT}")
    private String version;

    @EventListener(ContextClosedEvent.class)
    public void onShutdown() {
        log.info("[BOOT] Core Platform shutting down... [service={}, version={}]", serviceName, version);
    }
}
