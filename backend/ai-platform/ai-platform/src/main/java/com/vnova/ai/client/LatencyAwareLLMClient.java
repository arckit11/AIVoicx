package com.vnova.ai.client;

import com.vnova.ai.config.LLMPerformanceProperties;
import com.vnova.ai.metrics.LLMMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import reactor.core.publisher.Mono;

import java.util.Objects;

public final class LatencyAwareLLMClient implements LLMClient {

    private static final Logger log = LoggerFactory.getLogger(LatencyAwareLLMClient.class);

    private final LLMClient delegate;
    private final LLMMetrics metrics;
    private final long slowThresholdMillis;

    public LatencyAwareLLMClient(LLMClient delegate,
                                 LLMPerformanceProperties performanceProperties,
                                 LLMMetrics metrics) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        this.metrics = Objects.requireNonNull(metrics, "metrics must not be null");
        Objects.requireNonNull(performanceProperties, "performanceProperties must not be null");
        this.slowThresholdMillis = performanceProperties.getSlowResponseThresholdMillis();
    }

    @Override
    public Mono<LLMResponse> invoke(LLMRequest request) {
        Objects.requireNonNull(request, "LLMRequest must not be null");

        final String provider = delegate.providerName();
        final String model = request.model();
        final String requestId = request.requestId();

        return Mono.deferContextual(ctx -> {
            final long startNanos = System.nanoTime();
            final String tenantId = String.valueOf(ctx.getOrDefault("tenantId", "SYSTEM"));
            final String sessionId = String.valueOf(ctx.getOrDefault("sessionId", "SYSTEM"));

            metrics.recordRequest(provider, model);

            return delegate.invoke(request)
                    .doOnSuccess(response -> {
                        if (response == null) return;

                        long latencyMillis = elapsedMillis(startNanos);
                        metrics.recordSuccess(provider, model, latencyMillis);

                        // Always log all responses for DB insertion
                        logLatency(provider, model, requestId, latencyMillis, "SUCCESS", tenantId, sessionId);
                    })
                    .doOnError(error -> {
                        long latencyMillis = elapsedMillis(startNanos);
                        metrics.recordError(provider, model, latencyMillis);

                        // Always log errors
                        logLatency(provider, model, requestId, latencyMillis, "FAILURE", tenantId, sessionId);
                    });
        });
    }

    @Override
    public String providerName() {
        return delegate.providerName();
    }

    public long slowThresholdMillis() {
        return slowThresholdMillis;
    }

    private static long elapsedMillis(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    private void logLatency(String provider, String model,
                            String requestId, long latencyMillis, String outcome,
                            String tenantId, String sessionId) {

        try (MDC.MDCCloseable pMdc = MDC.putCloseable("provider", provider);
             MDC.MDCCloseable mMdc = MDC.putCloseable("model", model != null ? model : "unknown");
             MDC.MDCCloseable lMdc = MDC.putCloseable("latencyMillis", String.valueOf(latencyMillis));
             MDC.MDCCloseable oMdc = MDC.putCloseable("outcome", outcome);
             MDC.MDCCloseable cMdc = MDC.putCloseable("correlationId", requestId != null ? requestId : "UNKNOWN");
             MDC.MDCCloseable tMdc = MDC.putCloseable("tenantId", tenantId != null ? tenantId : "SYSTEM");
             MDC.MDCCloseable sMdc = MDC.putCloseable("sessionId", sessionId != null ? sessionId : "SYSTEM")) {

            if (latencyMillis > slowThresholdMillis) {
                log.warn("Slow LLM response detected: {} ms (threshold: {} ms)", latencyMillis, slowThresholdMillis);
            } else {
                // Log fast responses at DEBUG level for DB insertion
                log.debug("LLM request completed: {} ms", latencyMillis);
            }
        }
    }
}