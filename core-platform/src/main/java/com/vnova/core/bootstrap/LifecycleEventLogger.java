package com.vnova.core.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.boot.context.event.ApplicationFailedEvent;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.event.ApplicationStartingEvent;
import org.springframework.boot.context.event.SpringApplicationEvent;
import org.springframework.context.ApplicationListener;

import java.time.Instant;

/**
 * Listener for Spring Boot lifecycle events.
 * Provides structured logging for the bootstrap process.
 */
public class LifecycleEventLogger implements ApplicationListener<SpringApplicationEvent> {

    private static final Logger log = LoggerFactory.getLogger(LifecycleEventLogger.class);
    private static final String PREFIX = "[BOOTSTRAP]";
    private static final String VERSION = LifecycleEventLogger.class.getPackage().getImplementationVersion();

    @Override
    public void onApplicationEvent(@org.springframework.lang.NonNull SpringApplicationEvent event) {
        String bootId = BootContext.getBootId();
        Instant timestamp = Instant.ofEpochMilli(event.getTimestamp());

        if (event instanceof ApplicationStartingEvent) {
            log.info("{} Starting application v{}... | BootID={} | Timestamp={}",
                    PREFIX, VERSION != null ? VERSION : "unknown", bootId, timestamp);
        } else if (event instanceof ApplicationEnvironmentPreparedEvent) {
            log.info("{} Environment prepared successfully | BootID={} | Timestamp={}",
                    PREFIX, bootId, timestamp);
        } else if (event instanceof ApplicationReadyEvent) {
            log.info("{} Application is READY | BootID={} | Timestamp={}",
                    PREFIX, bootId, timestamp);
        } else if (event instanceof ApplicationFailedEvent failedEvent) {
            log.error("{} Application FAILED to start | BootID={} | Timestamp={} | Reason={}",
                    PREFIX, bootId, timestamp, failedEvent.getException().getMessage());
        }
    }
}
