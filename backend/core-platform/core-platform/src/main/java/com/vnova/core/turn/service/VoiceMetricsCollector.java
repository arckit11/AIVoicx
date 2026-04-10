package com.vnova.core.turn.service;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Collects and exposes voice conversation metrics for observability.
 * Integrates with Micrometer for Prometheus/Grafana dashboards.
 */
@Service
public class VoiceMetricsCollector {

    private static final Logger log = LoggerFactory.getLogger(VoiceMetricsCollector.class);

    private final MeterRegistry meterRegistry;
    private final ConcurrentHashMap<String, AtomicInteger> counters;

    public VoiceMetricsCollector(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.counters = new ConcurrentHashMap<>();
    }

    /**
     * Record overall turn processing latency.
     */
    public void recordTurnLatency(long latencyMs) {
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            Thread.sleep(0); // Placeholder - latency already measured
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        sample.stop(Timer.builder("turn.latency")
                .description("End-to-end turn processing latency")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry));

        meterRegistry.timer("turn.latency").record(Duration.ofMillis(latencyMs));
    }

    /**
     * Record STT latency.
     */
    public void recordSttLatency(long latencyMs) {
        meterRegistry.timer("stt.latency")
                .record(Duration.ofMillis(latencyMs));
    }

    /**
     * Record TTS latency.
     */
    public void recordTtsLatency(long latencyMs) {
        meterRegistry.timer("tts.latency")
                .record(Duration.ofMillis(latencyMs));
    }

    /**
     * Record error occurrence.
     */
    public void recordError(String errorType) {
        meterRegistry.counter("turn.errors", "type", errorType).increment();
        log.debug("Error recorded | type={}", errorType);
    }

    /**
     * Record successful recovery.
     */
    public void recordRecovery(String strategy) {
        meterRegistry.counter("turn.recoveries", "strategy", strategy).increment();
        log.debug("Recovery recorded | strategy={}", strategy);
    }

    /**
     * Record STT failure.
     */
    public void recordSttFailure(String reason) {
        meterRegistry.counter("stt.failures", "reason", reason).increment();
    }

    /**
     * Record TTS failure.
     */
    public void recordTtsFailure(String reason) {
        meterRegistry.counter("tts.failures", "reason", reason).increment();
    }

    /**
     * Record user interruption.
     */
    public void recordInterruption() {
        meterRegistry.counter("turn.interruptions").increment();
    }

    /**
     * Record turn as completed.
     */
    public void recordTurnCompleted() {
        meterRegistry.counter("turn.completed").increment();
    }

    /**
     * Record turn as failed.
     */
    public void recordTurnFailed(String reason) {
        meterRegistry.counter("turn.failed", "reason", reason).increment();
    }

    /**
     * Record active sessions gauge.
     */
    public void recordActiveSessions(int count) {
        meterRegistry.gauge("session.active", count);
    }

    /**
     * Record context cache hit.
     */
    public void recordContextCacheHit() {
        meterRegistry.counter("context.cache.hits").increment();
    }

    /**
     * Record context cache miss.
     */
    public void recordContextCacheMiss() {
        meterRegistry.counter("context.cache.misses").increment();
    }

    /**
     * Record decision type.
     */
    public void recordDecisionType(String decision) {
        meterRegistry.counter("speech.output.decisions", "type", decision).increment();
    }

    /**
     * Get gauge for retrieving current metrics.
     */
    public double getAverageTurnLatency() {
        Timer timer = meterRegistry.find("turn.latency").timer();
        if (timer != null) {
            return timer.mean(java.util.concurrent.TimeUnit.MILLISECONDS);
        }
        return 0.0;
    }

    /**
     * Get error rate (errors / completed).
     */
    public double getErrorRate() {
        double errors = getCounterValue("turn.errors");
        double completed = getCounterValue("turn.completed");
        if (completed == 0) return 0.0;
        return (errors / completed) * 100;
    }

    private double getCounterValue(String counterName) {
        try {
            return meterRegistry.counter(counterName).count();
        } catch (Exception e) {
            return 0.0;
        }
    }
}
