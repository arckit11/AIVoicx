package com.vnova.core.memory.cleanup;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.vnova.core.memory.config.SessionMemoryProperties;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.service.MemoryService;

import reactor.core.publisher.Mono;

/**
 * Reactive background scheduler that purges expired sessions based on
 * the configured inactivity TTL from {@link SessionMemoryProperties}.
 */
@Component
public class SessionCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(SessionCleanupScheduler.class);

    private final SessionRepository sessionRepository;
    private final MemoryService memoryService;
    private final SessionMemoryProperties sessionMemoryProperties;

    public SessionCleanupScheduler(SessionRepository sessionRepository,
            MemoryService memoryService,
            SessionMemoryProperties sessionMemoryProperties) {
        this.sessionRepository = sessionRepository;
        this.memoryService = memoryService;
        this.sessionMemoryProperties = sessionMemoryProperties;
    }

    /**
     * Periodically cleanup expired sessions.
     * Rate is driven by {@code memory.session.cleanup-rate-minutes}.
     */
<<<<<<< HEAD
    @Scheduled(fixedDelayString = "${memory.session.cleanup-rate-ms:300000}")
=======
    @Scheduled(fixedRateString = "${vnova.session.cleanup-rate:PT5M}", initialDelayString = "${vnova.session.cleanup-initial-delay:PT10S}")
    @Transactional
>>>>>>> origin/main
    public void cleanup() {
        log.debug("Starting background session cleanup...");

        Instant threshold = Instant.now().minus(sessionMemoryProperties.getTtlDuration());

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
