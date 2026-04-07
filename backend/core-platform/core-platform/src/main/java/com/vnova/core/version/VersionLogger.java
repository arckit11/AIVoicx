package com.vnova.core.version;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Emits startup/shutdown version identity logs in a consistent format.
 */
@Component
public class VersionLogger {

    private static final Logger log = LoggerFactory.getLogger(VersionLogger.class);

    private final VersionService versionService;

    public VersionLogger(VersionService versionService) {
        this.versionService = versionService;
    }

    public void logStartup(String bootInstanceId, long startupDurationMs) {
        VersionInfo info = versionService.getVersionInfo();

        log.info("=== SERVICE STARTUP ===");
        log.info("Service: {}", info.serviceName());
        log.info("Version: {}", info.version());
        log.info("Build Version: {}", info.buildVersion());
        log.info("Commit: {}", info.commitHash());
        log.info("Build Time: {}", info.buildTime());
        log.info("Environment: {}", info.environment());
        log.info("Startup Time: {}", info.startupTimestamp());
        log.info("Boot Instance ID: {}", bootInstanceId);
        log.info("Startup Duration Ms: {}", startupDurationMs);
        log.info("=======================");
    }

    public void logShutdown(String bootInstanceId, String statusTag, long uptimeMs) {
        VersionInfo info = versionService.getVersionInfo();
        Instant timestamp = Instant.now();

        log.info("=== SERVICE SHUTDOWN ===");
        log.info("Service: {}", info.serviceName());
        log.info("Version: {}", info.version());
        log.info("Build Version: {}", info.buildVersion());
        log.info("Commit: {}", info.commitHash());
        log.info("Environment: {}", info.environment());
        log.info("Boot Instance ID: {}", bootInstanceId);
        log.info("Status: {}", statusTag);
        log.info("Uptime Ms: {}", uptimeMs);
        log.info("Timestamp: {}", timestamp);
        log.info("========================");
    }
}
