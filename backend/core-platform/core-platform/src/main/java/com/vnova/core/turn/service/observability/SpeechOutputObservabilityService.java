package com.vnova.core.turn.service.observability;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Comprehensive observability service for speech output system.
 * Tracks metrics, logs decisions, and supports debugging.
 */
@Service
public class SpeechOutputObservabilityService {

    private static final Logger log = LoggerFactory.getLogger(SpeechOutputObservabilityService.class);

    // Metrics counters
    private final ConcurrentHashMap<String, AtomicLong> metricCounters = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicLong> latencyAggregates = new ConcurrentHashMap<>();

    /**
     * Record a speech output decision.
     */
    public Mono<Void> recordDecision(
            UUID turnId,
            String decision,
            String reason,
            long analysisTimeMs
    ) {
        return Mono.fromRunnable(() -> {
            String metricKey = "decision_" + decision;
            metricCounters.computeIfAbsent(metricKey, k -> new AtomicLong()).incrementAndGet();
            
            log.info("Speech output decision recorded | turnId={} | decision={} | reason={} | analysisMs={}",
                    turnId, decision, reason, analysisTimeMs);
        });
    }

    /**
     * Record action confirmation event.
     */
    public Mono<Void> recordConfirmation(
            UUID turnId,
            String actionType,
            boolean approved,
            long durationMs
    ) {
        return Mono.fromRunnable(() -> {
            String metricKey = approved ? "confirmation_approved" : "confirmation_rejected";
            metricCounters.computeIfAbsent(metricKey, k -> new AtomicLong()).incrementAndGet();
            
            log.info("Confirmation recorded | turnId={} | action={} | approved={} | durationMs={}",
                    turnId, actionType, approved, durationMs);
        });
    }

    /**
     * Record clarification event.
     */
    public Mono<Void> recordClarification(
            UUID turnId,
            String ambiguity,
            String userSelection,
            long durationMs
    ) {
        return Mono.fromRunnable(() -> {
            metricCounters.computeIfAbsent("clarification_resolved", k -> new AtomicLong()).incrementAndGet();
            
            log.info("Clarification recorded | turnId={} | ambiguity={} | selection={} | durationMs={}",
                    turnId, ambiguity, userSelection, durationMs);
        });
    }

    /**
     * Record latency measurement.
     */
    public Mono<Void> recordLatency(String operationType, long latencyMs) {
        return Mono.fromRunnable(() -> {
            String metricKey = "latency_" + operationType;
            AtomicLong existing = latencyAggregates.computeIfAbsent(metricKey, k -> new AtomicLong());
            existing.addAndGet(latencyMs);
            
            // Every 100th operation, log stats
            if (metricCounters.computeIfAbsent("latency_samples_" + operationType, k -> new AtomicLong())
                    .incrementAndGet() % 100 == 0) {
                long totalLatency = existing.get();
                long samples = metricCounters.get("latency_samples_" + operationType).get();
                long avgLatency = samples > 0 ? totalLatency / samples : 0;
                log.info("Latency stats | operation={} | avg={}ms | samples={}", 
                        operationType, avgLatency, samples);
            }
        });
    }

    /**
     * Record TTS error event.
     */
    public Mono<Void> recordTtsError(
            UUID turnId,
            String errorType,
            boolean recovered
    ) {
        return Mono.fromRunnable(() -> {
            String metricKey = recovered ? "tts_error_recovered" : "tts_error_failed";
            metricCounters.computeIfAbsent(metricKey, k -> new AtomicLong()).incrementAndGet();
            
            log.warn("TTS error recorded | turnId={} | error={} | recovered={}",
                    turnId, errorType, recovered);
        });
    }

    /**
     * Record interruption event.
     */
    public Mono<Void> recordInterruption(
            UUID turnId,
            long audioElapsedMs,
            long shutdownTimeMs
    ) {
        return Mono.fromRunnable(() -> {
            metricCounters.computeIfAbsent("interruptions", k -> new AtomicLong()).incrementAndGet();
            
            log.info("Interruption recorded | turnId={} | audioElapsedMs={} | shutdownMs={}",
                    turnId, audioElapsedMs, shutdownTimeMs);
        });
    }

    /**
     * Get current metrics snapshot.
     */
    public Mono<String> getMetricsSnapshot() {
        return Mono.fromCallable(() -> {
            StringBuilder sb = new StringBuilder("=== Speech Output Metrics ===\n");
            
            metricCounters.forEach((key, value) -> 
                sb.append(key).append(": ").append(value.get()).append("\n")
            );
            
            return sb.toString();
        });
    }
}
