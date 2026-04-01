package com.vnova.ai.client;

import com.vnova.ai.config.LLMResilienceProperties;
import com.vnova.ai.config.LLMRetryProperties;
import com.vnova.ai.error.LLMException;
import com.vnova.ai.event.LLMErrorEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;
import reactor.util.retry.RetryBackoffSpec;

import java.time.Duration;
import java.util.Objects;

/**
 * Retry-aware decorator for any {@link LLMClient}.
 *
 * <p>
 * Wraps the delegate (typically a {@link SafeLLMClient}) with Reactor's
 * {@link Retry#backoff} strategy, retrying <em>only</em> failures whose
 * {@link LLMException#isRetryable()} flag is {@code true}.
 * </p>
 *
 * <h3>Event emission</h3>
 * <p>
 * Error events ({@link LLMErrorEvent}) are emitted <b>only on final failure</b>
 * (after all retry attempts are exhausted or for non-retryable errors).
 * Intermediate retry failures do <em>not</em> trigger event emission — this
 * prevents duplicate events flooding the observability pipeline.
 * </p>
 *
 * <h3>Retry behaviour</h3>
 * <ul>
 * <li><b>Retryable errors</b> (TIMEOUT, RATE_LIMIT, PROVIDER_ERROR,
 * NETWORK_ERROR) are retried up to configured attempts with delay.</li>
 * <li><b>Non-retryable errors</b> (AUTHENTICATION_ERROR, INVALID_RESPONSE)
 * fail immediately — no retry is attempted.</li>
 * </ul>
 *
 * @since 1.0.0
 */
public final class RetryableLLMClient implements LLMClient {

    private static final Logger log = LoggerFactory.getLogger(RetryableLLMClient.class);

    private final LLMClient delegate;
    private final RetryBackoffSpec retrySpec;
    private final int maxAttempts;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Primary constructor using {@link LLMResilienceProperties}.
     *
     * @param delegate             the client to wrap (must not be {@code null})
     * @param resilienceProperties unified resilience config
     * @param eventPublisher       platform event publisher for final-failure events
     *                             (nullable)
     */
    public RetryableLLMClient(LLMClient delegate,
            LLMResilienceProperties resilienceProperties,
            ApplicationEventPublisher eventPublisher) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        Objects.requireNonNull(resilienceProperties, "resilienceProperties must not be null");

        this.maxAttempts = resilienceProperties.getRetryAttempts();
        this.eventPublisher = eventPublisher;

        this.retrySpec = Retry
                .backoff(resilienceProperties.getRetryAttempts(),
                        Duration.ofMillis(resilienceProperties.getRetryDelayMillis()))
                .jitter(0.5)
                .filter(RetryableLLMClient::isRetryableError)
                .doBeforeRetry(signal -> {
                    Throwable failure = signal.failure();
                    long attempt = signal.totalRetries() + 1;
                    String errorType = failure instanceof LLMException llmEx
                            ? llmEx.errorType().name()
                            : failure.getClass().getSimpleName();
                    String provider = failure instanceof LLMException llm
                            ? llm.provider()
                            : delegate.providerName();
                    String model = failure instanceof LLMException llm2
                            ? llm2.model()
                            : "unknown";
                    String correlationId = failure instanceof LLMException llm3
                            ? (llm3.requestId() != null ? llm3.requestId() : "UNKNOWN")
                            : "UNKNOWN";

                    try (MDC.MDCCloseable pMdc = MDC.putCloseable("provider", provider);
                            MDC.MDCCloseable mMdc = MDC.putCloseable("model", model);
                            MDC.MDCCloseable eMdc = MDC.putCloseable("errorType", errorType);
                            MDC.MDCCloseable rMdc = MDC.putCloseable("retryAttempt",
                                    String.valueOf(attempt));
                            MDC.MDCCloseable rmMdc = MDC.putCloseable("maxRetryAttempts",
                                    String.valueOf(maxAttempts));
                            MDC.MDCCloseable cMdc = MDC.putCloseable("correlationId",
                                    correlationId)) {
                        log.warn("LLM retry attempt {}/{} for error [{}]: {}",
                                attempt, maxAttempts, errorType, failure.getMessage());
                    }
                })
                .onRetryExhaustedThrow((spec, signal) -> {
                    Throwable lastFailure = signal.failure();
                    String provider = lastFailure instanceof LLMException llm
                            ? llm.provider()
                            : delegate.providerName();
                    String model = lastFailure instanceof LLMException llm2
                            ? llm2.model()
                            : "unknown";
                    String errorType = lastFailure instanceof LLMException llm3
                            ? llm3.errorType().name()
                            : "PROVIDER_ERROR";
                    String correlationId = lastFailure instanceof LLMException llm4
                            ? (llm4.requestId() != null ? llm4.requestId() : "UNKNOWN")
                            : "UNKNOWN";

                    try (MDC.MDCCloseable pMdc = MDC.putCloseable("provider", provider);
                            MDC.MDCCloseable mMdc = MDC.putCloseable("model", model);
                            MDC.MDCCloseable eMdc = MDC.putCloseable("errorType", errorType);
                            MDC.MDCCloseable rMdc = MDC.putCloseable("retryAttempt",
                                    String.valueOf(signal.totalRetries()));
                            MDC.MDCCloseable rmMdc = MDC.putCloseable("maxRetryAttempts",
                                    String.valueOf(maxAttempts));
                            MDC.MDCCloseable cMdc = MDC.putCloseable("correlationId",
                                    correlationId)) {
                        log.error("LLM retries exhausted after {} attempts. Last error: {}",
                                signal.totalRetries(), lastFailure.getMessage());
                    }

                    if (lastFailure instanceof LLMException) {
                        return (LLMException) lastFailure;
                    }
                    return new LLMException(
                            com.vnova.ai.error.LLMErrorType.PROVIDER_ERROR,
                            delegate.providerName(),
                            "unknown",
                            null,
                            "Retries exhausted: " + lastFailure.getMessage(),
                            lastFailure);
                });
    }

    /**
     * Legacy constructor using {@link LLMRetryProperties} (backwards
     * compatibility).
     */
    public RetryableLLMClient(LLMClient delegate, LLMRetryProperties retryProperties) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        Objects.requireNonNull(retryProperties, "retryProperties must not be null");

        this.maxAttempts = retryProperties.getMaxAttempts();
        this.eventPublisher = null;

        this.retrySpec = Retry
                .backoff(retryProperties.getMaxAttempts(),
                        Duration.ofMillis(retryProperties.getInitialDelayMs()))
                .maxBackoff(Duration.ofMillis(retryProperties.getMaxDelayMs()))
                .jitter(retryProperties.getJitterFactor())
                .filter(RetryableLLMClient::isRetryableError)
                .doBeforeRetry(signal -> {
                    Throwable failure = signal.failure();
                    long attempt = signal.totalRetries() + 1;
                    String errorType = failure instanceof LLMException llmEx
                            ? llmEx.errorType().name()
                            : failure.getClass().getSimpleName();
                    String provider = failure instanceof LLMException llm
                            ? llm.provider()
                            : delegate.providerName();
                    String model = failure instanceof LLMException llm2
                            ? llm2.model()
                            : "unknown";
                    String correlationId = failure instanceof LLMException llm3
                            ? (llm3.requestId() != null ? llm3.requestId() : "UNKNOWN")
                            : "UNKNOWN";

                    try (MDC.MDCCloseable pMdc = MDC.putCloseable("provider", provider);
                            MDC.MDCCloseable mMdc = MDC.putCloseable("model", model);
                            MDC.MDCCloseable eMdc = MDC.putCloseable("errorType", errorType);
                            MDC.MDCCloseable rMdc = MDC.putCloseable("retryAttempt",
                                    String.valueOf(attempt));
                            MDC.MDCCloseable rmMdc = MDC.putCloseable("maxRetryAttempts",
                                    String.valueOf(maxAttempts));
                            MDC.MDCCloseable cMdc = MDC.putCloseable("correlationId",
                                    correlationId)) {
                        log.warn("LLM retry attempt {}/{} for error [{}]: {}",
                                attempt, maxAttempts, errorType, failure.getMessage());
                    }
                })
                .onRetryExhaustedThrow((spec, signal) -> {
                    Throwable lastFailure = signal.failure();
                    String provider = lastFailure instanceof LLMException llm
                            ? llm.provider()
                            : delegate.providerName();
                    String model = lastFailure instanceof LLMException llm2
                            ? llm2.model()
                            : "unknown";
                    String errorType = lastFailure instanceof LLMException llm3
                            ? llm3.errorType().name()
                            : "PROVIDER_ERROR";
                    String correlationId = lastFailure instanceof LLMException llm4
                            ? (llm4.requestId() != null ? llm4.requestId() : "UNKNOWN")
                            : "UNKNOWN";

                    try (MDC.MDCCloseable pMdc = MDC.putCloseable("provider", provider);
                            MDC.MDCCloseable mMdc = MDC.putCloseable("model", model);
                            MDC.MDCCloseable eMdc = MDC.putCloseable("errorType", errorType);
                            MDC.MDCCloseable rMdc = MDC.putCloseable("retryAttempt",
                                    String.valueOf(signal.totalRetries()));
                            MDC.MDCCloseable rmMdc = MDC.putCloseable("maxRetryAttempts",
                                    String.valueOf(maxAttempts));
                            MDC.MDCCloseable cMdc = MDC.putCloseable("correlationId",
                                    correlationId)) {
                        log.error("LLM retries exhausted after {} attempts. Last error: {}",
                                signal.totalRetries(), lastFailure.getMessage());
                    }

                    if (lastFailure instanceof LLMException) {
                        return (LLMException) lastFailure;
                    }
                    return new LLMException(
                            com.vnova.ai.error.LLMErrorType.PROVIDER_ERROR,
                            delegate.providerName(),
                            "unknown",
                            null,
                            "Retries exhausted: " + lastFailure.getMessage(),
                            lastFailure);
                });
    }

    /**
     * Convenience constructor with sensible defaults (no event publisher).
     */
    public RetryableLLMClient(LLMClient delegate) {
        this(delegate, defaultRetryProperties());
    }

    @Override
    public Mono<LLMResponse> invoke(LLMRequest request) {
        Mono<LLMResponse> pipeline;

        if (maxAttempts <= 0) {
            pipeline = delegate.invoke(request);
        } else {
            pipeline = delegate.invoke(request)
                    .retryWhen(retrySpec);
        }

        // Emit error event ONLY on the final failure (after retries are exhausted)
        return pipeline.onErrorResume(throwable -> Mono.deferContextual(ctx -> {
            if (throwable instanceof LLMException ex && eventPublisher != null) {
                String tenantId = ctx.getOrDefault("tenantId", "SYSTEM");
                String sessionId = ctx.getOrDefault("sessionId", "SYSTEM");

                try {
                    eventPublisher.publishEvent(new LLMErrorEvent(
                            tenantId, sessionId, ex.provider(), ex.model(),
                            ex.errorType(), ex.getMessage(), ex.timestamp(),
                            ex.requestId()));
                } catch (Exception pubEx) {
                    log.warn("Failed to publish LLMErrorEvent: {}", pubEx.getMessage());
                }
            }
            return Mono.error(throwable);
        }));
    }

    @Override
    public String providerName() {
        return delegate.providerName();
    }

    // ─────────────────────────────────────────────────────────────
    // Retry filter
    // ─────────────────────────────────────────────────────────────

    private static boolean isRetryableError(Throwable throwable) {
        return throwable instanceof LLMException llmEx && llmEx.isRetryable();
    }

    private static LLMRetryProperties defaultRetryProperties() {
        return new LLMRetryProperties();
    }
}
