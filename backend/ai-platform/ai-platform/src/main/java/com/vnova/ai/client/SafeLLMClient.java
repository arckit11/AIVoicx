package com.vnova.ai.client;

import com.vnova.ai.error.LLMErrorType;
import com.vnova.ai.error.LLMException;
import com.vnova.ai.error.LLMProviderException;
import com.vnova.ai.error.LLMRateLimitException;
import com.vnova.ai.error.LLMResponseParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.Objects;
import java.util.concurrent.TimeoutException;

/**
 * Defensive wrapper around any {@link LLMClient} implementation.
 *
 * <p>
 * This is the <b>single entry-point</b> through which the rest of the
 * platform should invoke LLM providers. It ensures that:
 * </p>
 * <ul>
 * <li>Every provider-specific exception is caught and converted into a
 * well-typed {@link LLMException} — raw vendor errors <em>never</em>
 * escape this layer.</li>
 * <li>Failures are logged with full context (provider, model, requestId)
 * before re-signalling.</li>
 * <li>Null / blank responses from the provider are treated as
 * {@link LLMErrorType#INVALID_RESPONSE} errors.</li>
 * </ul>
 *
 * <h3>Usage</h3>
 * 
 * <pre>{@code
 * LLMClient openAiClient = new OpenAiAdapter(webClient, props);
 * SafeLLMClient safe = new SafeLLMClient(openAiClient);
 *
 * safe.invoke(request)
 *         .subscribe(
 *                 response -> handleSuccess(response),
 *                 error -> handleError((LLMException) error));
 * }</pre>
 *
 * @since 1.0.0
 */
public final class SafeLLMClient implements LLMClient {

    private static final Logger log = LoggerFactory.getLogger(SafeLLMClient.class);

    private final LLMClient delegate;

    /**
     * @param delegate the raw provider adapter to wrap (must not be {@code null})
     */
    public SafeLLMClient(LLMClient delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate LLMClient must not be null");
    }

    @Override
    public Mono<LLMResponse> invoke(LLMRequest request) {
        Objects.requireNonNull(request, "LLMRequest must not be null");

        final String provider = delegate.providerName();
        final String model = request.model();
        final String requestId = request.requestId();

        return Mono.defer(() -> delegate.invoke(request))
                // return delegate.invoke(request)

                // ✅ STEP 1: RETRY FIRST (on raw exceptions)
                // .retryWhen(
                // reactor.util.retry.Retry.fixedDelay(2, java.time.Duration.ofMillis(100))
                // .filter(this::isRetryableError)
                // .onRetryExhaustedThrow((spec, signal) -> signal.failure())
                // )

                // ✅ STEP 2: MAP AFTER retry
                .onErrorMap(throwable -> {
                    if (throwable instanceof LLMException) {
                        return throwable;
                    }
                    return mapToLLMException(throwable, provider, model, requestId);
                })

                // ✅ STEP 3: VALIDATE response
                .flatMap(response -> {
                    if (response == null || isBlank(response.content())) {
                        log.warn("LLM provider '{}' (model: {}, requestId: {}) returned empty content",
                                provider, model, requestId);
                        return Mono.error(LLMException.of(
                                LLMErrorType.INVALID_RESPONSE,
                                provider,
                                model,
                                requestId,
                                "Provider returned null or blank content",
                                null));
                    }
                    return Mono.just(response);
                })

                // ✅ STEP 4: LOGGING
                .doOnError(LLMException.class, ex -> {
                    try (
                            var pId = org.slf4j.MDC.putCloseable("provider", provider);
                            var mId = org.slf4j.MDC.putCloseable("model", model);
                            var eId = org.slf4j.MDC.putCloseable("errorType", ex.errorType().name());
                            var cId = org.slf4j.MDC.putCloseable("correlationId",
                                    requestId != null ? requestId : "UNKNOWN")) {
                        log.error("LLM provider execution failed: {}", ex.getMessage());
                    }
                });
    }

    @Override
    public String providerName() {
        return delegate.providerName();
    }

    // ─────────────────────────────────────────────────────────────
    // Exception classification
    // ─────────────────────────────────────────────────────────────

    /**
     * Maps a raw throwable to the most appropriate {@link LLMException}.
     *
     * <p>
     * Classification order matters — more specific checks first.
     * </p>
     */
    private static LLMException mapToLLMException(Throwable throwable,
            String provider,
            String model,
            String requestId) {
        LLMErrorType errorType = classifyError(throwable);
        String message = buildMessage(errorType, throwable);

        return switch (errorType) {
            case RATE_LIMIT -> new LLMRateLimitException(provider, model, requestId, message, throwable);
            case PROVIDER_ERROR -> new LLMProviderException(provider, model, requestId, message, throwable);
            case INVALID_RESPONSE -> new LLMResponseParseException(provider, model, requestId, message, throwable);
            default -> LLMException.of(errorType, provider, model, requestId, message, throwable);
        };
    }

    /**
     * Classify a throwable into a standard {@link LLMErrorType}.
     */
    static LLMErrorType classifyError(Throwable throwable) {
        if (throwable == null) {
            return LLMErrorType.PROVIDER_ERROR;
        }

        // ── Timeout ──────────────────────────────────────────────
        if (throwable instanceof TimeoutException
                || throwable instanceof HttpTimeoutException
                || isReactorTimeout(throwable)) {
            return LLMErrorType.TIMEOUT;
        }

        // ── Network / IO ─────────────────────────────────────────
        if (throwable instanceof IOException
                || throwable instanceof java.net.ConnectException
                || throwable instanceof java.net.UnknownHostException) {
            return LLMErrorType.NETWORK_ERROR;
        }

        // ── Rate-limit (commonly signalled via specific exception messages
        // or HTTP 429 in WebClient responses) ──────────────────
        if (isRateLimitError(throwable)) {
            return LLMErrorType.RATE_LIMIT;
        }

        // ── Authentication (commonly signalled via HTTP 401/403) ──
        if (isAuthenticationError(throwable)) {
            return LLMErrorType.AUTHENTICATION_ERROR;
        }

        // ── Parsing / contract violations ────────────────────────
        if (throwable instanceof IllegalArgumentException
                || throwable instanceof ClassCastException
                || isJsonParsingError(throwable)) {
            return LLMErrorType.INVALID_RESPONSE;
        }

        // ── Fallback ─────────────────────────────────────────────
        return LLMErrorType.PROVIDER_ERROR;
    }

    // ── Heuristic helpers ────────────────────────────────────────

    private static boolean isReactorTimeout(Throwable throwable) {
        // Reactor signals timeouts as IllegalStateException("Timeout on ...")
        return throwable instanceof IllegalStateException
                && throwable.getMessage() != null
                && throwable.getMessage().toLowerCase().contains("timeout");
    }

    private static boolean isRateLimitError(Throwable throwable) {
        String msg = throwable.getMessage();
        if (msg == null)
            return false;
        String lower = msg.toLowerCase();
        return lower.contains("429")
                || lower.contains("rate limit")
                || lower.contains("rate_limit")
                || lower.contains("too many requests");
    }

    private static boolean isAuthenticationError(Throwable throwable) {
        String msg = throwable.getMessage();
        if (msg == null)
            return false;
        String lower = msg.toLowerCase();
        return lower.contains("401")
                || lower.contains("403")
                || lower.contains("unauthorized")
                || lower.contains("forbidden")
                || lower.contains("invalid api key")
                || lower.contains("authentication");
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    /**
     * Detects Jackson {@code JsonProcessingException} by class-name hierarchy,
     * avoiding a compile-time dependency on jackson-core.
     */
    private static boolean isJsonParsingError(Throwable throwable) {
        Class<?> clazz = throwable.getClass();
        while (clazz != null) {
            if (clazz.getName().equals("com.fasterxml.jackson.core.JsonProcessingException")) {
                return true;
            }
            clazz = clazz.getSuperclass();
        }
        return false;
    }

    private static String buildMessage(LLMErrorType errorType, Throwable throwable) {
        String cause = throwable.getMessage() != null ? throwable.getMessage() : throwable.getClass().getName();
        return "%s: %s".formatted(errorType.description(), cause);
    }
}
