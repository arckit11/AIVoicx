package com.vnova.core.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Listener for application shutdown events to log final state.
 */
@Component
public class ShutdownEventListener implements ApplicationListener<ContextClosedEvent> {

    private static final Logger log = LoggerFactory.getLogger(ShutdownEventListener.class);
    private static final String PREFIX = "[BOOTSTRAP]";

    private final ObjectProvider<SessionTracker> sessionTrackerProvider;

    public ShutdownEventListener(ObjectProvider<SessionTracker> sessionTrackerProvider) {
        this.sessionTrackerProvider = sessionTrackerProvider;
    }

    @Override
    public void onApplicationEvent(@org.springframework.lang.NonNull ContextClosedEvent event) {
        String bootId = BootContext.getBootId();
        SessionTracker sessionTracker = sessionTrackerProvider.getIfAvailable();
        long activeSessions = sessionTracker != null ? sessionTracker.getActiveSessionCount() : 0L;
        Instant timestamp = Instant.now();

        log.info("{} Shutdown sequence initiated | Active Sessions={} | BootID={} | Timestamp={}",
                PREFIX, activeSessions, bootId, timestamp);

        // Final cleanup or state reporting could go here
        log.info("{} Shutdown sequence completed", PREFIX);
    }
}
