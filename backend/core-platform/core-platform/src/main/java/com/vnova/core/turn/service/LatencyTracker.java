package com.vnova.core.turn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Tracks end-to-end latency for conversation turns.
 * Measures time from turn start to completion, logs SLA violations.
 */
@Service
public class LatencyTracker {

    private static final Logger log = LoggerFactory.getLogger(LatencyTracker.class);

    // SLA thresholds (in milliseconds)
    private static final long SLA_NATURAL_MS = 500;      // Natural feel: < 500ms
    private static final long SLA_ACCEPTABLE_MS = 1000;  // Acceptable: < 1s
    private static final long SLA_NOTICEABLE_MS = 2000;  // Noticeable: < 2s
    private static final long SLA_POOR_MS = 3000;        // Poor: < 3s (feels broken > 3s)

    private final Map<UUID, Long> turnStartTimes = new ConcurrentHashMap<>();
    private final AtomicLong totalTurns = new AtomicLong(0);
    private final AtomicLong slaViolations = new AtomicLong(0);

    /**
     * Record the start time for a turn.
     */
    public void recordTurnStart(UUID correlationId) {
        turnStartTimes.put(correlationId, System.nanoTime());
    }

    /**
     * Record turn completion and log latency with SLA status.
     */
    public void recordTurnComplete(UUID correlationId) {
        Long startNanoTime = turnStartTimes.remove(correlationId);
        if (startNanoTime == null) {
            log.warn("Turn completion without start: correlation={}", correlationId);
            return;
        }

        long latencyMs = (System.nanoTime() - startNanoTime) / 1_000_000;
        totalTurns.incrementAndGet();

        String slaStatus;
        if (latencyMs <= SLA_NATURAL_MS) {
            slaStatus = "✅ NATURAL";
        } else if (latencyMs <= SLA_ACCEPTABLE_MS) {
            slaStatus = "👍 ACCEPTABLE";
        } else if (latencyMs <= SLA_NOTICEABLE_MS) {
            slaStatus = "⚠️ NOTICEABLE";
        } else if (latencyMs <= SLA_POOR_MS) {
            slaStatus = "❌ POOR";
            slaViolations.incrementAndGet();
        } else {
            slaStatus = "🔴 BROKEN (> 3s)";
            slaViolations.incrementAndGet();
        }

        log.info("Turn latency report | correlation={} | latency={}ms | sla_status={} | " +
                "natural_target={}ms | acceptable_target={}ms | poor_threshold={}ms",
                correlationId, latencyMs, slaStatus, SLA_NATURAL_MS, SLA_ACCEPTABLE_MS, SLA_POOR_MS);

        if (latencyMs > SLA_POOR_MS) {
            log.warn("⚠️  SLA VIOLATION DETECTED | correlation={} | latency={}ms | threshold={}ms | " +
                    "violation_rate={}%",
                    correlationId, latencyMs, SLA_POOR_MS,
                    (slaViolations.get() * 100) / Math.max(1, totalTurns.get()));
        }
    }

    /**
     * Get current SLA violation rate.
     */
    public double getSLAViolationRate() {
        long total = totalTurns.get();
        if (total == 0) return 0.0;
        return (double) slaViolations.get() * 100 / total;
    }

    /**
     * Get total turns processed.
     */
    public long getTotalTurns() {
        return totalTurns.get();
    }

    /**
     * Get SLA violation count.
     */
    public long getSLAViolationCount() {
        return slaViolations.get();
    }

    /**
     * Reset metrics (e.g., for testing).
     */
    public void reset() {
        turnStartTimes.clear();
        totalTurns.set(0);
        slaViolations.set(0);
    }
}
