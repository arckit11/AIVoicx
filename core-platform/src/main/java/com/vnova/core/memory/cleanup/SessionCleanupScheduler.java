package com.vnova.core.memory.cleanup;

import com.vnova.core.config.SessionProperties;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.service.MemoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Reactive background scheduler that purges expired sessions based on
 * inactivity.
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
     */
    @Scheduled(fixedRateString = "${vnova.session.cleanup-rate:PT5M}")
    public void cleanup() {
        log.debug("Starting background session cleanup...");

        Instant threshold = Instant.now().minus(sessionProperties.getTtl());

        sessionRepository.findExpiredSessionIds(threshold)
                .flatMap(sessionId -> memoryService.purgeSession(sessionId)
                        .doOnError(e -> log.error("Failed to purge session {}: {}", sessionId, e.getMessage()))
                        .onErrorResume(e -> Mono.empty()))
                .collectList()
                .filter(list -> !list.isEmpty())
                .doOnNext(list -> log.info("Session cleanup completed for {} sessions", list.size()))
                .subscribe();
    }
}
