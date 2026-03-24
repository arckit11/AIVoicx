package com.vnova.ai.client;

import com.vnova.ai.config.LLMPerformanceProperties;
import com.vnova.ai.metrics.LLMMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import reactor.core.publisher.Mono;

import java.util.Objects;

/**
 * Latency-measuring decorator for any {@link LLMClient}.
 *
 * <p>
 * Captures the wall-clock time between an LLM request being dispatched
 * and the response (or failure) being received. Uses {@link System#nanoTime()}
 * for monotonic, high-resolution timing. The computed {@code latencyMillis} is:
 * </p>
 * <ul>
 * <li>Logged as a structured MDC field on <b>every</b> invocation
 * (success or failure).</li>
 * <li>Compared against the configured
 * {@link LLMPerformanceProperties#getSlowResponseThresholdMillis()
 * slowResponseThresholdMillis}. If exceeded, a WARN-level log is
 * emitted for observability.</li>
 * </ul>
 *
 * <h3>Composition order</h3>
 * <p>
 * This decorator sits at the <b>innermost</b> layer (wrapping the raw adapter)
 * so that it measures the latency of single, distinct HTTP requests to the
 * provider, rather than being skewed by retries and fallback logic.
 * </p>
 *
 * <h3>Thread safety</h3>
 * <p>
 * Stateless after construction (all fields {@code final}).
 * {@code System.nanoTime()} is captured per-subscription in a local
 * variable — safe for concurrent use.
 * </p>
 *
 * @since 1.0.0
 */
public final class LatencyAwareLLMClient implements LLMClient {

    private static final Logger log = LoggerFactory.getLogger(LatencyAwareLLMClient.class);

    private final LLMClient delegate;
    private final LLMMetrics metrics;
    private final long slowThresholdMillis;

    /**
     * @param delegate              the inner client to measure (usually the raw
     *                              adapter)
     * @param performanceProperties slow-response configuration
     * @param metrics               the metrics registry for LLM events
     */
    public LatencyAwareLLMClient(LLMClient delegate,
            LLMPerformanceProperties performanceProperties,
            LLMMetrics metrics) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        this.metrics = Objects.requireNonNull(metrics, "metrics must not be null");
        Objects.requireNonNull(performanceProperties, "performanceProperties must not be null");
        this.slowThresholdMillis = performanceProperties.getSlowResponseThresholdMillis();
        log.info("LatencyAwareLLMClient initialised with slow-response threshold = {} ms for provider '{}'",
                slowThresholdMillis, delegate.providerName());
    }

    @Override
    public Mono<LLMResponse> invoke(LLMRequest request) {
        Objects.requireNonNull(request, "LLMRequest must not be null");

        final String provider = delegate.providerName();
        final String model = request.model();
        final String requestId = request.requestId();

        return Mono.deferContextual(ctx -> {
            final long startNanos = System.nanoTime();
            final String tenantId = ctx.getOrDefault("tenantId", "SYSTEM");
            final String sessionId = ctx.getOrDefault("sessionId", "SYSTEM");

            metrics.recordRequest(provider, model);

            return delegate.invoke(request)
                    .doOnSuccess(response -> {
                        long latencyMillis = elapsedMillis(startNanos);
                        metrics.recordSuccess(provider, model, latencyMillis);
                        logLatency(provider, model, requestId, latencyMillis, "SUCCESS", tenantId, sessionId);
                    })
                    .doOnError(error -> {
                        long latencyMillis = elapsedMillis(startNanos);
                        metrics.recordError(provider, model, latencyMillis);
                        logLatency(provider, model, requestId, latencyMillis, "FAILURE", tenantId, sessionId);
                    });
        });
    }

    @Override
    public String providerName() {
        return delegate.providerName();
    }

    /**
     * Returns the configured slow-response threshold in milliseconds.
     */
    public long slowThresholdMillis() {
        return slowThresholdMillis;
    }

    // ── Internal ─────────────────────────────────────────────────

    private static long elapsedMillis(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    private void logLatency(String provider, String model,
            String requestId, long latencyMillis, String outcome,
            String tenantId, String sessionId) {
        try (MDC.MDCCloseable pMdc = MDC.putCloseable("provider", provider);
                MDC.MDCCloseable mMdc = MDC.putCloseable("model",
                        model != null ? model : "unknown");
                MDC.MDCCloseable lMdc = MDC.putCloseable("latencyMillis",
                        String.valueOf(latencyMillis));
                MDC.MDCCloseable oMdc = MDC.putCloseable("outcome", outcome);
                MDC.MDCCloseable cMdc = MDC.putCloseable("correlationId",
                        requestId != null ? requestId : "UNKNOWN");
                MDC.MDCCloseable tMdc = MDC.putCloseable("tenantId",
                        tenantId != null ? tenantId : "SYSTEM");
                MDC.MDCCloseable sMdc = MDC.putCloseable("sessionId",
                        sessionId != null ? sessionId : "SYSTEM")) {

            if (latencyMillis > slowThresholdMillis) {
                log.warn("Slow LLM response detected: {} ms (threshold: {} ms)",
                        latencyMillis, slowThresholdMillis);
            } else {
                log.debug("LLM request completed in {} ms", latencyMillis);
            }
        }
    }
}
