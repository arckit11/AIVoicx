package com.vnova.core.memory.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link SessionMetrics}.
 * Uses Micrometer's {@link SimpleMeterRegistry} — no Prometheus server needed.
 */
class SessionMetricsTest {

    private MeterRegistry registry;
    private SessionMetrics metrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        metrics = new SessionMetrics(registry);
    }

    @Test
    @DisplayName("sessionCreated should increment active gauge")
    void sessionCreatedShouldIncrementGauge() {
        metrics.sessionCreated("t1");
        metrics.sessionCreated("t1");

        double active = registry.get("vnova_sessions_active_current").gauge().value();
        assertEquals(2.0, active);
    }

    @Test
    @DisplayName("sessionExpired should increment counter and decrement gauge")
    void sessionExpiredShouldIncrementCounterAndDecrementGauge() {
        metrics.sessionCreated("t1");
        metrics.sessionCreated("t1");
        metrics.sessionExpired("t1");

        double expired = registry.get("vnova_sessions_expired_total").counter().count();
        double active = registry.get("vnova_sessions_active_current").gauge().value();

        assertEquals(1.0, expired);
        assertEquals(1.0, active);
    }

    @Test
    @DisplayName("sessionDeleted should decrement active gauge")
    void sessionDeletedShouldDecrementGauge() {
        metrics.sessionCreated("t1");
        metrics.sessionDeleted("t1");

        double active = registry.get("vnova_sessions_active_current").gauge().value();
        assertEquals(0.0, active);
    }

    @Test
    @DisplayName("gauge should not go below zero on cold-start expiry")
    void gaugeShouldNotUnderflow() {
        // Simulate cold-start: server restarted, no sessions tracked,
        // but Redis triggers an expired session detection
        metrics.sessionExpired("t1");

        double active = registry.get("vnova_sessions_active_current").gauge().value();
        assertEquals(0.0, active, "gauge must clamp at 0, never negative");

        double expired = registry.get("vnova_sessions_expired_total").counter().count();
        assertEquals(1.0, expired, "counter should still increment");
    }

    @Test
    @DisplayName("gauge should not underflow on delete without create")
    void gaugeShouldNotUnderflowOnOrphanDelete() {
        metrics.sessionDeleted("t1");

        double active = registry.get("vnova_sessions_active_current").gauge().value();
        assertEquals(0.0, active);
    }

    @Test
    @DisplayName("multiple lifecycle cycles should track correctly")
    void multipleLifecycleCycles() {
        metrics.sessionCreated("t1");
        metrics.sessionCreated("t2");
        metrics.sessionCreated("t1");
        metrics.sessionExpired("t1");
        metrics.sessionDeleted("t2");

        double active = registry.get("vnova_sessions_active_current").gauge().value();
        double expired = registry.get("vnova_sessions_expired_total").counter().count();

        assertEquals(1.0, active, "3 created - 1 expired - 1 deleted = 1");
        assertEquals(1.0, expired);
    }
}
