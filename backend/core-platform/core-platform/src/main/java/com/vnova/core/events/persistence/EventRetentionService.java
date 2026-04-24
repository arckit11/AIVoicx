package com.vnova.core.events.persistence;

import com.vnova.core.logging.AuditEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Service to manage event data retention and lifecycle.
 */
@Service
public class EventRetentionService {

    private static final Logger log = LoggerFactory.getLogger(EventRetentionService.class);
    private final AuditEventRepository repository;

    @Value("${platform.events.retention.days:30}")
    private int retentionDays;

    public EventRetentionService(AuditEventRepository repository) {
        this.repository = repository;
    }

    /**
     * Nightly task to purge expired audit events based on retention policy.
     */
    @Scheduled(cron = "0 0 2 * * *") // 2 AM every day
    public void purgeExpiredEvents() {
        if (retentionDays <= 0) {
            log.info("[Retention] Retention is disabled (retentionDays={})", retentionDays);
            return;
        }

        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        log.info("[Retention] Starting purge of events older than {} ({} days retention)", cutoff, retentionDays);

        repository.deleteByTimestampBefore(cutoff)
                .doOnSuccess(v -> log.info("[Retention] Purge completed successfully."))
                .doOnError(e -> log.error("[Retention] Purge failed: {}", e.getMessage()))
                .subscribe();
    }
}
