package com.vnova.core.memory.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Prometheus metrics for session lifecycle monitoring.
 *
 * <h3>Metrics exposed</h3>
 * <ul>
 * <li>{@code vnova_sessions_expired_total} — counter, incremented on every
 * {@code SESSION_EXPIRED} event.</li>
 * <li>{@code vnova_sessions_active_current} — gauge, tracks the approximate
 * number of active sessions in Redis.</li>
 * </ul>
 *
 * <h3>Extensibility</h3>
 * <p>
 * The API accepts an optional {@code tenantId} on every call. The current
 * implementation aggregates across tenants. To add per-tenant cardinality,
 * replace the global counter/gauge with tenant-tagged variants — the method
 * signatures already accept the tenant identifier.
 */
@Component
public class SessionMetrics {

    private static final String METRIC_PREFIX = "vnova_sessions";

    private final Counter expiredCounter;
    private final AtomicLong activeGauge;

    public SessionMetrics(MeterRegistry registry) {
        this.expiredCounter = Counter.builder(METRIC_PREFIX + "_expired_total")
                .description("Total number of expired sessions")
                .tags(Tags.empty())
                .register(registry);

        this.activeGauge = new AtomicLong(0);
        registry.gauge(METRIC_PREFIX + "_active_current",
                Tags.empty(),
                activeGauge);
    }

    /**
     * Increments the active session gauge when a new session is created.
     *
     * @param tenantId reserved for future per-tenant metrics
     */
    public void sessionCreated(String tenantId) {
        activeGauge.incrementAndGet();
    }

    /**
     * Decrements the active gauge and increments the expired counter.
     *
     * @param tenantId reserved for future per-tenant metrics
     */
    public void sessionExpired(String tenantId) {
        expiredCounter.increment();
        long current = activeGauge.decrementAndGet();
        if (current < 0) {
            // Guard against underflow on cold-start (server restarted
            // while sessions still existed in Redis)
            activeGauge.set(0);
        }
    }

    /**
     * Decrements the active gauge when a session is explicitly deleted.
     *
     * @param tenantId reserved for future per-tenant metrics
     */
    public void sessionDeleted(String tenantId) {
        long current = activeGauge.decrementAndGet();
        if (current < 0) {
            activeGauge.set(0);
        }
    }
}
