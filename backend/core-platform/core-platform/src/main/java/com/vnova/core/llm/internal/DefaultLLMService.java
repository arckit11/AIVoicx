package com.vnova.core.llm.internal;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import com.vnova.contracts.llm.LLMAdapter;
import com.vnova.contracts.llm.LLMException;
import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.contracts.llm.LLMService;
import com.vnova.observability.logging.LogConstants;

/**
 * Default, provider-agnostic implementation of {@link LLMService}.
 *
 * <p>
 * <b>INTERNAL</b> — platform components must inject {@link LLMService},
 * never this class directly. The bean is created by
 * {@link com.vnova.core.llm.LLMConfiguration} which wires the correct
 * adapter via {@link LLMAdapterFactory}.
 * </p>
 *
 * <h3>Responsibilities</h3>
 * <ul>
 * <li>Validate the incoming {@link LLMRequest}</li>
 * <li>Delegate to the configured {@link LLMAdapter}</li>
 * <li><b>Standardize the response</b> — guarantee that {@code content},
 * {@code providerName}, {@code tokenUsage}, and {@code latencyMs}
 * are always populated</li>
 * <li>Structured MDC logging on every call</li>
 * <li>Async support with MDC context propagation</li>
 * <li>Error wrapping</li>
 * </ul>
 *
 * @see LLMAdapter
 * @see LLMService
 * @see LogConstants
 */
public class DefaultLLMService implements LLMService {

    private static final Logger log = LoggerFactory.getLogger(DefaultLLMService.class);

    private final LLMAdapter adapter;

    public DefaultLLMService(LLMAdapter adapter) {
        this.adapter = Objects.requireNonNull(adapter, "LLMAdapter must not be null");
    }

    // ── synchronous ─────────────────────────────────────────────

    @Override
    public LLMResponse generate(LLMRequest request) {
        validateRequest(request);
        setMdc(request);

        String providerName = adapter.getProvider().name();
        int promptSize = request.getPrompt().length();
        Instant timestamp = Instant.now();

        log.info("[LLM] Initiating call  | provider={} | promptSize={} | timestamp={}",
                providerName, promptSize, timestamp);

        long startNanos = System.nanoTime();
        try {
            LLMResponse response = adapter.generate(request);

            long latencyMs = (System.nanoTime() - startNanos) / 1_000_000;

            // ── standardize the response ────────────────────────
            standardize(response, providerName, latencyMs);

            MDC.put(LogConstants.LLM_LATENCY_MS, String.valueOf(latencyMs));
            log.info("[LLM] Call succeeded  | provider={} | latencyMs={} | promptSize={} | tokensUsed={}",
                    providerName, latencyMs, promptSize, formatTokens(response));

            return response;

        } catch (LLMException ex) {
            long latencyMs = (System.nanoTime() - startNanos) / 1_000_000;
            MDC.put(LogConstants.LLM_LATENCY_MS, String.valueOf(latencyMs));
            log.warn("[LLM] Call failed     | provider={} | errorCode={} | latencyMs={} | message={}",
                    providerName, ex.getErrorCode(), latencyMs, ex.getMessage());
            throw ex;

        } catch (Exception ex) {
            long latencyMs = (System.nanoTime() - startNanos) / 1_000_000;
            MDC.put(LogConstants.LLM_LATENCY_MS, String.valueOf(latencyMs));
            log.error("[LLM] Unexpected error | provider={} | latencyMs={} | message={}",
                    providerName, latencyMs, ex.getMessage(), ex);
            throw new LLMException(
                    LLMException.ErrorCode.LLM_UNKNOWN_ERROR,
                    "Unexpected error during LLM call: " + ex.getMessage(),
                    ex);

        } finally {
            clearMdc();
        }
    }

    // ── asynchronous ────────────────────────────────────────────

    /**
     * Executes the LLM call asynchronously with MDC context propagation.
     *
     * <p>
     * Captures the calling thread's MDC context and restores it on the
     * async thread so that structured log fields (sessionId, tenantId,
     * etc.) are preserved across thread boundaries.
     * </p>
     */
    @Override
    public CompletableFuture<LLMResponse> generateAsync(LLMRequest request) {
        validateRequest(request);
        setMdc(request);

        String providerName = adapter.getProvider().name();
        int promptSize = request.getPrompt().length();
        Instant timestamp = Instant.now();

        log.info("[LLM] Initiating call  | provider={} | promptSize={} | timestamp={} | async=true",
                providerName, promptSize, timestamp);

        long startNanos = System.nanoTime();
        Map<String, String> callerMdc = MDC.getCopyOfContextMap();

        // Clear MDC from the calling thread immediately after logging the request
        clearMdc();

        return adapter.generateAsync(request)
                .orTimeout(5, TimeUnit.SECONDS)
                .handle((response, ex) -> {
                    // Restore MDC on the completion thread
                    if (callerMdc != null) {
                        MDC.setContextMap(callerMdc);
                    } else {
                        MDC.clear();
                    }

                    try {
                        long latencyMs = (System.nanoTime() - startNanos) / 1_000_000;
                        MDC.put(LogConstants.LLM_LATENCY_MS, String.valueOf(latencyMs));

                        if (ex != null) {
                            Throwable cause = (ex instanceof java.util.concurrent.CompletionException) ? ex.getCause()
                                    : ex;

                            if (cause instanceof TimeoutException || cause.getCause() instanceof TimeoutException) {
                                log.error("[LLM] Async call timed out after 5 seconds | provider={}", providerName);
                                throw new LLMException(
                                        LLMException.ErrorCode.LLM_TIMEOUT,
                                        "LLM call exceeded the 5-second timeout",
                                        cause);
                            }

                            if (cause instanceof LLMException) {
                                LLMException llmEx = (LLMException) cause;
                                log.warn(
                                        "[LLM] Call failed     | provider={} | errorCode={} | latencyMs={} | message={}",
                                        providerName, llmEx.getErrorCode(), latencyMs, llmEx.getMessage());
                                throw llmEx;
                            }

                            log.error("[LLM] Unexpected error | provider={} | latencyMs={} | message={}",
                                    providerName, latencyMs, cause.getMessage(), cause);
                            throw new LLMException(
                                    LLMException.ErrorCode.LLM_UNKNOWN_ERROR,
                                    "Unexpected error during async LLM call: " + cause.getMessage(),
                                    cause);
                        }

                        // ── standardize the response ────────────────────────
                        standardize(response, providerName, latencyMs);

                        log.info("[LLM] Call succeeded  | provider={} | latencyMs={} | promptSize={} | tokensUsed={}",
                                providerName, latencyMs, promptSize, formatTokens(response));

                        return response;
                    } finally {
                        clearMdc();
                    }
                });
    }

    // ── response standardization ────────────────────────────────

    private void standardize(LLMResponse response, String providerName, long latencyMs) {
        if (response == null) {
            throw new LLMException(
                    LLMException.ErrorCode.LLM_UNKNOWN_ERROR,
                    "Adapter returned null response");
        }

        if (response.getContent() == null) {
            response.setContent("");
        }

        if (response.getProviderName() == null || response.getProviderName().isBlank()) {
            response.setProviderName(providerName);
        }

        response.setLatencyMs(latencyMs);

        if (response.getTokenUsage() == null) {
            response.setTokenUsage(LLMResponse.TokenUsage.of(0, 0));
        }
    }

    private static String formatTokens(LLMResponse response) {
        LLMResponse.TokenUsage usage = response.getTokenUsage();
        if (usage == null) {
            return "n/a";
        }
        return String.valueOf(usage.getTotalTokens());
    }

    // ── MDC helpers ─────────────────────────────────────────────

    private void setMdc(LLMRequest request) {
        putIfPresent(LogConstants.SESSION_ID, request.getSessionId());
        putIfPresent(LogConstants.TENANT_ID, request.getTenantId());
        MDC.put(LogConstants.LLM_PROVIDER, adapter.getProvider().name());
        MDC.put(LogConstants.LLM_PROMPT_SIZE, String.valueOf(request.getPrompt().length()));
    }

    private void clearMdc() {
        MDC.remove(LogConstants.SESSION_ID);
        MDC.remove(LogConstants.TENANT_ID);
        MDC.remove(LogConstants.LLM_PROVIDER);
        MDC.remove(LogConstants.LLM_PROMPT_SIZE);
        MDC.remove(LogConstants.LLM_LATENCY_MS);
    }

    private static void putIfPresent(String key, String value) {
        if (value != null && !value.isBlank()) {
            MDC.put(key, value);
        }
    }

    // ── validation ──────────────────────────────────────────────

    private void validateRequest(LLMRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("LLMRequest must not be null");
        }
        if (request.getPrompt() == null) {
            throw new IllegalArgumentException("LLMRequest prompt must not be null");
        }
    }
}
