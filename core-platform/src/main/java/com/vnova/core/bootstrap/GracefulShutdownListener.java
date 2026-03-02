package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.logging.LifecycleEvent;
import com.vnova.core.version.VersionInfo;
import com.vnova.core.version.VersionLogger;
import com.vnova.core.version.VersionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Emits structured shutdown logs with runtime version identity.
 */
@Component
public class GracefulShutdownListener {

    private static final Logger log = LoggerFactory.getLogger(GracefulShutdownListener.class);

    private final CoreStartupOrchestrator startupOrchestrator;
    private final VersionService versionService;
    private final VersionLogger versionLogger;

    public GracefulShutdownListener(CoreStartupOrchestrator startupOrchestrator,
            VersionService versionService,
            VersionLogger versionLogger) {
        this.startupOrchestrator = startupOrchestrator;
        this.versionService = versionService;
        this.versionLogger = versionLogger;
    }

    @EventListener(ContextClosedEvent.class)
    public void onShutdown() {
        Instant shutdownStart = Instant.now();
        String statusTag = startupOrchestrator.isSystemReady() ? "[GRACEFUL]" : "[ERROR]";
        VersionInfo versionInfo = versionService.getVersionInfo();

        long uptimeMs = -1;
        if (startupOrchestrator.getStartTime() != null) {
            uptimeMs = Duration.between(startupOrchestrator.getStartTime(), shutdownStart).toMillis();
        }

        versionLogger.logShutdown(startupOrchestrator.getBootInstanceId(), statusTag, uptimeMs);

        long shutdownDurationMs = Duration.between(shutdownStart, Instant.now()).toMillis();
        log.info(
                "[LIFECYCLE] event={} | service={} | version={} | buildVersion={} | commitHash={} | environment={} | bootInstanceId={} | shutdownDurationMs={} | uptimeMs={} | status={} | timestamp={}",
                LifecycleEvent.SYSTEM_STOP,
                versionInfo.serviceName(),
                versionInfo.version(),
                versionInfo.buildVersion(),
                versionInfo.commitHash(),
                versionInfo.environment(),
                startupOrchestrator.getBootInstanceId(),
                shutdownDurationMs,
                uptimeMs,
                statusTag,
                Instant.now());

        // Flush log buffers — wrapped in try-catch to never block shutdown.
        try {
            var factory = LoggerFactory.getILoggerFactory();
            if (factory instanceof ch.qos.logback.classic.LoggerContext ctx) {
                ctx.stop();
            }
        } catch (Exception ex) {
            // Intentionally swallowed — logging failure must not prevent shutdown.
        }
    }
}
