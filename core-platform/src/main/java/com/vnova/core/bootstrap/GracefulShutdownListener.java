package com.vnova.core.bootstrap;

import com.vnova.core.config.CorePlatformProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Listens for application shutdown and logs a structured message.
 * Distinguishes graceful shutdown from error-triggered shutdown.
 */
@Component
public class GracefulShutdownListener {

    private static final Logger log = LoggerFactory.getLogger(GracefulShutdownListener.class);

    private final CorePlatformProperties properties;
    private final CoreStartupOrchestrator startupOrchestrator;

    @Value("${spring.profiles.active:default}")
    private String environment;

    public GracefulShutdownListener(CorePlatformProperties properties,
            CoreStartupOrchestrator startupOrchestrator) {
        this.properties = properties;
        this.startupOrchestrator = startupOrchestrator;
    }

    @EventListener(ContextClosedEvent.class)
    public void onShutdown() {
        String tag = startupOrchestrator.isSystemReady() ? "[GRACEFUL]" : "[ERROR]";
        log.info("""
                [BOOT][SHUTDOWN]{}
                  BootInstanceId={}
                  Service={}
                  Version={}
                  Environment={}
                  Timestamp={}""",
                tag, startupOrchestrator.getBootInstanceId(),
                properties.getName(), properties.getVersion(), environment, Instant.now());
        log.info("[BOOT] Shutdown log completed.");

        // Flush log buffers to ensure nothing is lost before JVM exits
        var factory = LoggerFactory.getILoggerFactory();
        if (factory instanceof ch.qos.logback.classic.LoggerContext ctx) {
            ctx.stop();
        }
    }
}
