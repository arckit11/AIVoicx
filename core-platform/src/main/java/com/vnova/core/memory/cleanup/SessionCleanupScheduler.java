package com.vnova.core.memory.cleanup;

import com.vnova.core.config.SessionProperties;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.service.MemoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;

/**
 * Background scheduler that purges expired sessions based on inactivity.
 */
@Component
public class SessionCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(SessionCleanupScheduler.class);

    private final SessionRepository sessionRepository;
    private final MemoryService memoryService;
    private final SessionProperties sessionProperties;

    public SessionCleanupScheduler(SessionRepository sessionRepository,
            MemoryService memoryService,
            SessionProperties sessionProperties) {
        this.sessionRepository = sessionRepository;
        this.memoryService = memoryService;
        this.sessionProperties = sessionProperties;
    }

    /**
     * Periodically cleanup expired sessions.
     * Rate is configurable via vnova.session.cleanup-rate (default 5m).
     */
    @Scheduled(fixedRateString = "${vnova.session.cleanup-rate:PT5M}", initialDelayString = "${vnova.session.cleanup-initial-delay:PT10S}")
    @Transactional
    public void cleanup() {
        log.debug("Starting background session cleanup...");

        Instant threshold = Instant.now().minus(sessionProperties.getTtl());
        Collection<String> expiredSessionIds = sessionRepository.findExpiredSessionIds(threshold);

        if (expiredSessionIds.isEmpty()) {
            return;
        }

        log.info("Found {} expired sessions to purge", expiredSessionIds.size());

        for (String sessionId : expiredSessionIds) {
            try {
                memoryService.purgeSession(sessionId);
            } catch (Exception e) {
                log.error("Failed to purge session {}: {}", sessionId, e.getMessage());
            }
        }

        log.info("Session cleanup completed successfully");
    }
}
