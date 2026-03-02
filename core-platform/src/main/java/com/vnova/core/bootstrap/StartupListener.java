package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.logging.LifecycleEvent;
import com.vnova.core.version.VersionInfo;
import com.vnova.core.version.VersionLogger;
import com.vnova.core.version.VersionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Emits startup lifecycle logs after the application is fully ready.
 */
@Component
public class StartupListener {

    private static final Logger log = LoggerFactory.getLogger(StartupListener.class);

    private final ConfigurableEnvironment environment;
    private final CoreStartupOrchestrator startupOrchestrator;
    private final VersionService versionService;
    private final VersionLogger versionLogger;

    public StartupListener(ConfigurableEnvironment environment,
            CoreStartupOrchestrator startupOrchestrator,
            VersionService versionService,
            VersionLogger versionLogger) {
        this.environment = environment;
        this.startupOrchestrator = startupOrchestrator;
        this.versionService = versionService;
        this.versionLogger = versionLogger;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        VersionInfo versionInfo = versionService.getVersionInfo();
        versionLogger.logStartup(startupOrchestrator.getBootInstanceId(), startupOrchestrator.getStartupDurationMs());

        String[] activeProfiles = environment.getActiveProfiles();
        String[] defaultProfiles = environment.getDefaultProfiles();
        if (activeProfiles.length > 0) {
            log.info("[BOOT] Active Profiles={}", String.join(", ", activeProfiles));
        } else {
            log.info("[BOOT] Active Profiles=none (defaults={})", String.join(", ", defaultProfiles));
        }

        log.info(
                "[LIFECYCLE] event={} | service={} | version={} | buildVersion={} | commitHash={} | environment={} | bootInstanceId={} | durationMs={} | timestamp={}",
                LifecycleEvent.SYSTEM_START,
                versionInfo.serviceName(),
                versionInfo.version(),
                versionInfo.buildVersion(),
                versionInfo.commitHash(),
                versionInfo.environment(),
                startupOrchestrator.getBootInstanceId(),
                startupOrchestrator.getStartupDurationMs(),
                Instant.now());
    }
}
