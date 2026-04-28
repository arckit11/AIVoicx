package com.vnova.ai.config;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.beans.factory.annotation.Qualifier;

import com.vnova.ai.client.FallbackLLMClient;
import com.vnova.ai.client.LLMClient;
import com.vnova.ai.client.LatencyAwareLLMClient;
import com.vnova.ai.client.RetryableLLMClient;
import com.vnova.ai.client.SafeLLMClient;
import com.vnova.ai.client.TimeoutLLMClient;
import com.vnova.ai.client.GeminiLLMClient;
import com.vnova.ai.metrics.LLMMetrics;

/**
 * Auto-configuration that assembles the resilient LLM client stack.
 *
 * <p>
 * Composition order (inside → outside):
 * </p>
 * <ol>
 * <li><b>Raw provider adapter</b> — implements {@link LLMClient}
 * (e.g. {@code OpenAiAdapter}) and is contributed by a separate
 * provider-specific configuration.</li>
 * <li>{@link TimeoutLLMClient} — enforces the configured request
 * timeout and cancels hanging requests.</li>
 * <li>{@link LatencyAwareLLMClient} — measures per-request latency
 * and emits slow-response warnings.</li>
 * <li>{@link SafeLLMClient} — normalises all vendor exceptions
 * (including timeout) into {@link com.vnova.ai.error.LLMException}.</li>
 * <li>{@link RetryableLLMClient} — adds configurable retry with
 * backoff for transient failures. Emits error events on final failure.</li>
 * <li>{@link FallbackLLMClient} — (optional) routes to a fallback
 * provider when the primary fails after retries.</li>
 * </ol>
 *
 * <p>
 * The {@code @Primary} bean is the fully-wrapped, production-ready
 * client that the rest of the application should inject.
 * </p>
 *
 * @since 1.0.0
 */
@Configuration
@EnableConfigurationProperties({ LlmProperties.class, LLMRetryProperties.class, LLMResilienceProperties.class,
        LLMTimeoutProperties.class, LLMPerformanceProperties.class })
public class LLMClientConfig {

    private static final Logger log = LoggerFactory.getLogger(LLMClientConfig.class);

    /**
     * Registers the raw provider adapter used as the innermost LLM client.
     */
    @Bean(name = "rawLLMClient")
    public LLMClient rawLLMClient(LlmProperties properties, LLMTimeoutProperties timeoutProperties) {
        return new GeminiLLMClient(
                properties.getApiKey(),
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent",
                Duration.ofMillis(timeoutProperties.getRequestTimeoutMillis()));
    }

    /**
     * Wraps the raw provider adapter with timeout enforcement.
     */
    @Bean
    public TimeoutLLMClient timeoutLLMClient(@Qualifier("rawLLMClient") LLMClient rawClient,
            LLMTimeoutProperties timeoutProperties) {
        Duration requestTimeout = Duration.ofMillis(timeoutProperties.getRequestTimeoutMillis());
        log.info("Wrapping LLM provider '{}' with timeout = {} ms",
                rawClient.providerName(), requestTimeout.toMillis());
        return new TimeoutLLMClient(rawClient, requestTimeout);
    }

    /**
     * Wraps the timeout-protected client with latency measurement.
     */
    @Bean
    public LatencyAwareLLMClient latencyAwareLLMClient(TimeoutLLMClient timeoutClient,
            LLMPerformanceProperties performanceProperties,
            LLMMetrics metrics) {
        log.info("Wrapping timeout-protected LLM client with latency measurement (slow threshold = {} ms)",
                performanceProperties.getSlowResponseThresholdMillis());
        return new LatencyAwareLLMClient(timeoutClient, performanceProperties, metrics);
    }

    /**
     * Wraps the latency-aware client with error normalisation.
     *
     * <p>
     * {@link SafeLLMClient} catches all provider-specific exceptions and
     * normalises them into {@link com.vnova.ai.error.LLMException}.
     * It does <b>not</b> emit events — that responsibility belongs to
     * the outermost {@link RetryableLLMClient}.
     * </p>
     */
    @Bean
    public SafeLLMClient safeLLMClient(LatencyAwareLLMClient latencyClient) {
        log.info("Wrapping LLM provider '{}' with SafeLLMClient error handling",
                latencyClient.providerName());
        return new SafeLLMClient(latencyClient);
    }

    /**
     * Adds retry resilience on top of the safe client.
     *
     * <p>
     * Uses {@link LLMResilienceProperties} for retry configuration.
     * Error events are emitted <b>only on final failure</b>.
     * </p>
     */
    @Bean
    public RetryableLLMClient retryableLLMClient(SafeLLMClient safeClient,
            LLMResilienceProperties resilienceProperties,
            ApplicationEventPublisher eventPublisher) {
        resilienceProperties.validate();
        log.info("Enabling LLM resilience policy: {}", resilienceProperties);
        return new RetryableLLMClient(safeClient, resilienceProperties, eventPublisher);
    }

    /**
     * The <b>primary</b> {@link LLMClient} bean that all application code injects.
     *
     * <p>
     * When {@code llm.resilience.fallback-enabled = true}, the retry client
     * is wrapped in a {@link FallbackLLMClient} that routes to the configured
     * fallback provider on final failure. The fallback provider is resolved
     * from the Spring context by its bean name and wrapped in its own
     * {@link TimeoutLLMClient} + {@link SafeLLMClient} to ensure timeout
     * protection and error normalisation.
     * </p>
     *
     * <p>
     * When fallback is disabled, this simply returns the retry client as-is.
     * </p>
     */
    @Bean
    @Primary
    @SuppressWarnings("null")
    public LLMClient resilientLLMClient(RetryableLLMClient retryClient,
            LLMResilienceProperties resilienceProperties,
            LLMTimeoutProperties timeoutProperties,
            ApplicationEventPublisher eventPublisher,
            ApplicationContext applicationContext) {
        resilienceProperties.validate();

        if (!resilienceProperties.isFallbackEnabled()) {
            log.info("LLM fallback is disabled — using primary provider only");
            return retryClient;
        }

        String fallbackName = resilienceProperties.getFallbackProvider();

        // Resolve fallback provider from the Spring context by bean name
        LLMClient fallbackRaw;
        try {
            fallbackRaw = applicationContext.getBean(fallbackName, LLMClient.class);
        } catch (Exception ex) {
            log.error("Failed to resolve fallback LLM provider bean '{}': {}. " +
                    "Fallback is disabled.", fallbackName, ex.getMessage());
            return retryClient;
        }

        // Wrap fallback in TimeoutLLMClient + LatencyAwareLLMClient + SafeLLMClient for
        // full protection
        Duration requestTimeout = Duration.ofMillis(timeoutProperties.getRequestTimeoutMillis());
        LLMClient fallbackWithTimeout = new TimeoutLLMClient(fallbackRaw, requestTimeout);
        LLMClient fallbackWithLatency = new LatencyAwareLLMClient(fallbackWithTimeout,
                applicationContext.getBean(LLMPerformanceProperties.class),
                applicationContext.getBean(LLMMetrics.class));
        LLMClient safeFallback = new SafeLLMClient(fallbackWithLatency);

        log.info("LLM fallback enabled: primary='{}' → fallback='{}' (timeout={}ms)",
                retryClient.providerName(), fallbackName, requestTimeout.toMillis());
        return new FallbackLLMClient(retryClient, safeFallback, fallbackName, eventPublisher);
    }
}
