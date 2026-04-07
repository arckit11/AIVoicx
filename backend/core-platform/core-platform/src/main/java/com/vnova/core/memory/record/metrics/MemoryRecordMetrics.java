package com.vnova.core.memory.record.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Operational metrics for memory-record read/write/conflict/cache behavior.
 */
@Component
@ConditionalOnProperty(prefix = "vnova.memory.record", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MemoryRecordMetrics {

    private final Counter memoryReadCounter;
    private final Counter memoryWriteCounter;
    private final Counter memoryConflictCounter;
    private final Counter expiredRecordsRemovedCounter;

    private final AtomicLong cacheHits = new AtomicLong();
    private final AtomicLong cacheMisses = new AtomicLong();

    public MemoryRecordMetrics(MeterRegistry registry) {
        this.memoryReadCounter = Counter.builder("memory_read_count")
                .description("Total number of memory reads")
                .register(registry);
        this.memoryWriteCounter = Counter.builder("memory_write_count")
                .description("Total number of memory writes")
                .register(registry);
        this.memoryConflictCounter = Counter.builder("memory_conflicts")
                .description("Total number of optimistic locking or idempotency conflicts")
                .register(registry);
        this.expiredRecordsRemovedCounter = Counter.builder("expired_records_removed")
                .description("Total expired memory records removed by cleanup")
                .register(registry);

        Gauge.builder("cache_hit_rate", this, MemoryRecordMetrics::cacheHitRate)
                .description("Cache hit ratio for memory hot reads")
                .register(registry);
    }

    public void incrementReads() {
        memoryReadCounter.increment();
    }

    public void incrementWrites() {
        memoryWriteCounter.increment();
    }

    public void incrementConflicts() {
        memoryConflictCounter.increment();
    }

    public void incrementExpiredRemoved(long amount) {
        if (amount <= 0) {
            return;
        }
        expiredRecordsRemovedCounter.increment(amount);
    }

    public void markCacheHit() {
        cacheHits.incrementAndGet();
    }

    public void markCacheMiss() {
        cacheMisses.incrementAndGet();
    }

    public double cacheHitRate() {
        long hits = cacheHits.get();
        long misses = cacheMisses.get();
        long total = hits + misses;
        if (total == 0L) {
            return 0.0d;
        }
        return (double) hits / total;
    }
}
