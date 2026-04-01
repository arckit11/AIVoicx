package com.vnova.core.memory.record.scheduler;

import com.vnova.core.memory.record.service.MemoryRecordService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled cleanup for expired memory records.
 */
@Component
@ConditionalOnProperty(prefix = "vnova.memory.record", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MemoryLifecycleScheduler {

    private static final Logger log = LoggerFactory.getLogger(MemoryLifecycleScheduler.class);

    private final MemoryRecordService memoryRecordService;

    public MemoryLifecycleScheduler(MemoryRecordService memoryRecordService) {
        this.memoryRecordService = memoryRecordService;
    }

    @Scheduled(fixedDelayString = "${vnova.memory.record.expiry-scan-ms:60000}")
    public void purgeExpiredRecords() {
        memoryRecordService.purgeExpiredRecords()
                .doOnNext(removed -> {
                    if (removed > 0) {
                        log.info("[MEMORY] expired records removed={}", removed);
                    }
                })
                .onErrorResume(ex -> {
                    log.warn("[MEMORY] expiry cleanup failed: {}", ex.getMessage());
                    return reactor.core.publisher.Mono.empty();
                })
                .subscribe();
    }
}
