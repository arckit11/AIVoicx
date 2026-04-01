package com.vnova.ai.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LLMMetricsTest {

    private MeterRegistry registry;
    private LLMMetrics metrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        metrics = new LLMMetrics(registry);
    }

    @Test
    @DisplayName("recordRequest increments the request count metric with tags")
    void recordRequest_IncrementsCounter() {
        metrics.recordRequest("openai", "gpt-4");

        Counter counter = registry.get("llm.request.count")
                .tag("provider", "openai")
                .tag("model", "gpt-4")
                .counter();

        assertEquals(1.0, counter.count());
    }

    @Test
    @DisplayName("recordSuccess increments success counter and records latency")
    void recordSuccess_IncrementsCounterAndTimer() {
        metrics.recordSuccess("anthropic", "claude-3", 1000L);

        Counter counter = registry.get("llm.request.success")
                .tag("provider", "anthropic")
                .tag("model", "claude-3")
                .counter();

        Timer timer = registry.get("llm.request.latency")
                .tag("provider", "anthropic")
                .tag("model", "claude-3")
                .timer();

        assertEquals(1.0, counter.count());
        assertEquals(1L, timer.count());
        assertEquals(1000.0, timer.totalTime(TimeUnit.MILLISECONDS));
        assertEquals(1000.0, timer.max(TimeUnit.MILLISECONDS));
    }

    @Test
    @DisplayName("recordError increments error counter and records latency")
    void recordError_IncrementsCounterAndTimer() {
        metrics.recordError("openai", null, 5000L);

        Counter counter = registry.get("llm.request.error")
                .tag("provider", "openai")
                .tag("model", "unknown")
                .counter();

        Timer timer = registry.get("llm.request.latency")
                .tag("provider", "openai")
                .tag("model", "unknown")
                .timer();

        assertEquals(1.0, counter.count());
        assertEquals(1L, timer.count());
        assertEquals(5000.0, timer.totalTime(TimeUnit.MILLISECONDS));
    }
}
