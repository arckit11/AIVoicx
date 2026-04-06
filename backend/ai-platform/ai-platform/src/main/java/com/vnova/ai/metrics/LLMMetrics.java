package com.vnova.ai.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Performance metrics schema for the LLM abstraction layer.
 *
 * <p>
 * This class encapsulates Micrometer metric definitions for all LLM
 * interactions,
 * ensuring standardized metric names and dimensions across all providers.
 * </p>
 *
 * <h3>Metrics Exposed</h3>
 * <ul>
 * <li>{@code llm.request.count} (Counter): Total number of requests
 * dispatched.</li>
 * <li>{@code llm.request.success} (Counter): Total number of successful
 * requests.</li>
 * <li>{@code llm.request.error} (Counter): Total number of failed requests
 * (including timeouts).</li>
 * <li>{@code llm.request.latency} (Timer): Execution duration of requests.
 * Automatically
 * provides {@code count}, {@code sum}, and {@code max} (for maxLatencyMillis)
 * in
 * most monitoring systems (e.g., Prometheus).</li>
 * </ul>
 *
 * <h3>Dimensions</h3>
 * All metrics are tagged with:
 * <ul>
 * <li>{@code provider}: The LLM provider (e.g., openai, anthropic)</li>
 * <li>{@code model}: The requested model formulation (e.g., gpt-4)</li>
 * </ul>
 */
@Component
public class LLMMetrics {

    private final MeterRegistry registry;

    public LLMMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    /**
     * Records a new request being dispatched.
     *
     * @param provider the LLM provider name
     * @param model    the requested model string
     */
    public void recordRequest(String provider, String model) {
        Counter.builder("llm.request.count")
                .description("Total number of LLM requests dispatched")
                .tag("provider", provider)
                .tag("model", model != null ? model : "unknown")
                .register(registry)
                .increment();
    }

    /**
     * Records a successful request and its execution latency.
     *
     * @param provider      the LLM provider name
     * @param model         the requested model string
     * @param latencyMillis execution duration in milliseconds
     */
    public void recordSuccess(String provider, String model, long latencyMillis) {
        String safeModel = model != null ? model : "unknown";

        Counter.builder("llm.request.success")
                .description("Total number of successful LLM responses")
                .tag("provider", provider)
                .tag("model", safeModel)
                .register(registry)
                .increment();

        recordLatency(provider, safeModel, latencyMillis);
    }

    /**
     * Records a failed request and its execution duration before failure.
     *
     * @param provider      the LLM provider name
     * @param model         the requested model string
     * @param latencyMillis time taken before the failure occurred
     */
    public void recordError(String provider, String model, long latencyMillis) {
        String safeModel = model != null ? model : "unknown";

        Counter.builder("llm.request.error")
                .description("Total number of failed LLM requests")
                .tag("provider", provider)
                .tag("model", safeModel)
                .register(registry)
                .increment();

        recordLatency(provider, safeModel, latencyMillis);
    }

    /**
     * Internal helper to record latency to a Micrometer Timer.
     * Timers inherently maintain count, total sum, and maximum recorded durations.
     */
    private void recordLatency(String provider, String model, long latencyMillis) {
        Timer.builder("llm.request.latency")
                .description("Latency distribution of LLM requests")
                .tag("provider", provider)
                .tag("model", model)
                // Timers automatically manage "maxLatencyMillis" in compatible metrics backends
                .register(registry)
                .record(latencyMillis, TimeUnit.MILLISECONDS);
    }
}
