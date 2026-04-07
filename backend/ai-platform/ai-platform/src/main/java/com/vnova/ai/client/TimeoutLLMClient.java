package com.vnova.ai.client;

import com.vnova.ai.error.LLMTimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeoutException;

/**
 * Timeout-enforcing decorator for any {@link LLMClient}.
 *
 * <p>
 * Applies a configurable request timeout to every LLM invocation using
 * Reactor's {@link Mono#timeout(Duration)}. When the timeout is exceeded:
 * </p>
 * <ol>
 * <li>The pending subscription is <b>cancelled</b> — no threads remain
 * blocked and the underlying HTTP connection is released.</li>
 * <li>A {@link LLMTimeoutException} is signalled with full metadata
 * (provider, model, requestId, configured timeout value).</li>
 * </ol>
 *
 * <h3>Thread safety</h3>
 * <p>
 * This class is stateless (after construction) and safe for concurrent
 * use from multiple threads. The underlying Reactor scheduler handles
 * timeout scheduling without blocking any thread.
 * </p>
 *
 * <h3>Composition order</h3>
 * 
 * <pre>{@code
 * LLMClient raw = new OpenAiAdapter(webClient, props);
 * LLMClient timeout = new TimeoutLLMClient(raw, requestTimeout); // ← timeout first
 * LLMClient safe = new SafeLLMClient(timeout); // error normalisation
 * LLMClient retry = new RetryableLLMClient(safe, retryProps); // retry layer
 * }</pre>
 *
 * <p>
 * <b>Why timeout sits below SafeLLMClient:</b> The timeout cancels the
 * raw provider Mono and emits a {@code TimeoutException}. SafeLLMClient's
 * error classifier then recognises it as a TIMEOUT and wraps it in
 * {@link LLMTimeoutException}. This keeps timeout detection in a single
 * place and avoids duplicating classification logic.
 * </p>
 *
 * @since 1.0.0
 */
public final class TimeoutLLMClient implements LLMClient {

    private static final Logger log = LoggerFactory.getLogger(TimeoutLLMClient.class);

    private final LLMClient delegate;
    private final Duration requestTimeout;

    /**
     * @param delegate       the raw provider adapter to wrap
     * @param requestTimeout maximum duration to wait for a response;
     *                       must be positive
     */
    public TimeoutLLMClient(LLMClient delegate, Duration requestTimeout) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        this.requestTimeout = Objects.requireNonNull(requestTimeout, "requestTimeout must not be null");
        if (requestTimeout.isZero() || requestTimeout.isNegative()) {
            throw new IllegalArgumentException(
                    "requestTimeout must be positive, got: " + requestTimeout);
        }
        log.info("TimeoutLLMClient initialised with timeout = {} ms for provider '{}'",
                requestTimeout.toMillis(), delegate.providerName());
    }

    @Override
    public Mono<LLMResponse> invoke(LLMRequest request) {
        Objects.requireNonNull(request, "LLMRequest must not be null");

        final String provider = delegate.providerName();
        final String model = request.model();
        final String requestId = request.requestId();

        return delegate.invoke(request)
                // ── Enforce timeout ──────────────────────────────
                // When exceeded, Reactor:
                // 1. Cancels the upstream subscription (releasing the HTTP connection).
                // 2. Signals a TimeoutException.
                .timeout(requestTimeout)
                // ── Map TimeoutException → LLMTimeoutException ──
                .onErrorMap(TimeoutLLMClient::isTimeoutError,
                        throwable -> {
                            try (MDC.MDCCloseable pMdc = MDC.putCloseable("provider", provider);
                                    MDC.MDCCloseable mMdc = MDC.putCloseable("model",
                                            model != null ? model : "unknown");
                                    MDC.MDCCloseable tMdc = MDC.putCloseable("timeoutMillis",
                                            String.valueOf(requestTimeout.toMillis()));
                                    MDC.MDCCloseable eMdc = MDC.putCloseable("errorType", "TIMEOUT");
                                    MDC.MDCCloseable cMdc = MDC.putCloseable("correlationId",
                                            requestId != null ? requestId : "UNKNOWN")) {
                                log.warn("LLM request timed out after {} ms",
                                        requestTimeout.toMillis());
                            }
                            return LLMTimeoutException.of(
                                    provider,
                                    model,
                                    requestId,
                                    requestTimeout,
                                    throwable);
                        });
    }

    @Override
    public String providerName() {
        return delegate.providerName();
    }

    /**
     * Returns the configured request timeout.
     */
    public Duration requestTimeout() {
        return requestTimeout;
    }

    // ── Helpers ──────────────────────────────────────────────────

    /**
     * Detects timeout-related exceptions emitted by Reactor's
     * {@link Mono#timeout(Duration)}.
     */
    private static boolean isTimeoutError(Throwable throwable) {
        return throwable instanceof TimeoutException
                || throwable instanceof java.net.http.HttpTimeoutException
                || (throwable instanceof IllegalStateException
                        && throwable.getMessage() != null
                        && throwable.getMessage().toLowerCase().contains("timeout"));
    }
}
