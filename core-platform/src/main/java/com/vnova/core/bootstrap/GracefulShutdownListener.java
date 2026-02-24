package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.logging.LifecycleEvent;
import com.vnova.core.bootstrap.properties.PlatformProperties;
import com.vnova.core.config.CorePlatformProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Listens for application shutdown and emits a structured {@code SYSTEM_STOP}
 * lifecycle event. Distinguishes graceful shutdown from error-triggered
 * shutdown.
 *
 * <p>
 * The lifecycle event is tagged with {@code [LIFECYCLE]} for easy filtering.
 * Includes shutdown duration and uptime since boot.
 * </p>
 */
@Component
public class GracefulShutdownListener {

    private static final Logger log = LoggerFactory.getLogger(GracefulShutdownListener.class);

    private final CorePlatformProperties properties;
    private final PlatformProperties platformProperties;
    private final CoreStartupOrchestrator startupOrchestrator;

    public GracefulShutdownListener(CorePlatformProperties properties,
            PlatformProperties platformProperties,
            CoreStartupOrchestrator startupOrchestrator) {
        this.properties = properties;
        this.platformProperties = platformProperties;
        this.startupOrchestrator = startupOrchestrator;
    }

    @EventListener(ContextClosedEvent.class)
    public void onShutdown() {
        Instant shutdownStart = Instant.now();
        String tag = startupOrchestrator.isSystemReady() ? "[GRACEFUL]" : "[ERROR]";

        // Calculate uptime if startup time is available
        long uptimeMs = -1;
        if (startupOrchestrator.getStartTime() != null) {
            uptimeMs = Duration.between(startupOrchestrator.getStartTime(), shutdownStart).toMillis();
        }

        log.info("""
                [BOOT][SHUTDOWN]{}
                  BootInstanceId={}
                  Service={}
                  Version={}
                  Environment={}
                  Timestamp={}
                  UptimeMs={}""",
                tag, startupOrchestrator.getBootInstanceId(),
                properties.getName(), properties.getVersion(),
                platformProperties.getEnvironment(), shutdownStart, uptimeMs);

        // Structured SYSTEM_STOP lifecycle event — tagged for easy filtering
        long shutdownDurationMs = Duration.between(shutdownStart, Instant.now()).toMillis();
        log.info(
                "[LIFECYCLE] event={} | service={} | version={} | environment={} | bootInstanceId={} | shutdownDurationMs={} | uptimeMs={} | status={} | timestamp={}",
                LifecycleEvent.SYSTEM_STOP,
                properties.getName(), properties.getVersion(),
                platformProperties.getEnvironment(), startupOrchestrator.getBootInstanceId(),
                shutdownDurationMs, uptimeMs, tag, Instant.now());

        log.info("[BOOT] Shutdown log completed.");

        // Flush log buffers — wrapped in try-catch to never block shutdown
        try {
            var factory = LoggerFactory.getILoggerFactory();
            if (factory instanceof ch.qos.logback.classic.LoggerContext ctx) {
                ctx.stop();
            }
        } catch (Exception ex) {
            // Intentionally swallowed — logging failure must not prevent shutdown
        }
    }
}
