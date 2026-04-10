package com.vnova.core.turn.service;

import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;
import java.time.Duration;

/**
 * Configurable retry strategy for TTS provider calls.
 * Implements exponential backoff with jitter to handle transient failures.
 */
public class TtsRetryPolicy {

    private final int maxRetries;
    private final long initialBackoffMs;
    private final long maxBackoffMs;
    private final double backoffMultiplier;
    private final boolean useJitter;

    /**
     * @param maxRetries maximum number of retry attempts (default: 3)
     * @param initialBackoffMs initial backoff duration in milliseconds (default: 100ms)
     * @param maxBackoffMs maximum backoff duration in milliseconds (default: 5000ms)
     * @param backoffMultiplier exponential backoff multiplier (default: 2.0)
     * @param useJitter whether to add randomization to backoff times (default: true)
     */
    public TtsRetryPolicy(
            int maxRetries,
            long initialBackoffMs,
            long maxBackoffMs,
            double backoffMultiplier,
            boolean useJitter
    ) {
        this.maxRetries = maxRetries;
        this.initialBackoffMs = initialBackoffMs;
        this.maxBackoffMs = maxBackoffMs;
        this.backoffMultiplier = backoffMultiplier;
        this.useJitter = useJitter;
    }

    /**
     * Factory method with sensible defaults.
     */
    public static TtsRetryPolicy defaults() {
        return new TtsRetryPolicy(3, 100, 5000, 2.0, true);
    }

    /**
     * Creates a Reactor Retry specification for TTS calls.
     * Only retries on transient failures (network errors, 5xx status codes).
     */
    public Retry buildRetrySpec() {
        return Retry.backoff(maxRetries, Duration.ofMillis(initialBackoffMs))
                .maxBackoff(Duration.ofMillis(maxBackoffMs))
                .multiplier(backoffMultiplier)
                .jitter(useJitter ? 0.1 : 0.0)
                .filter(throwable -> isRetryable(throwable))
                .doBeforeRetry(signal -> {
                    long retryCount = signal.totalRetries();
                    // Logging handled by TextToSpeechStage
                })
                .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) -> retrySignal.failure());
    }

    /**
     * Determines if an exception is transient and should be retried.
     * Permanent failures (auth, validation) are not retried.
     */
    private boolean isRetryable(Throwable throwable) {
        if (throwable == null) {
            return false;
        }

        // Network errors are retryable
        if (throwable instanceof java.io.IOException || 
            throwable instanceof java.net.SocketException ||
            throwable instanceof java.net.ConnectException ||
            throwable instanceof java.util.concurrent.TimeoutException) {
            return true;
        }

        // TTS provider errors: only retry on server errors or rate limiting
        if (throwable instanceof com.vnova.core.turn.exception.TtsProviderException ttsEx) {
            int httpStatus = ttsEx.getHttpStatus();
            // Retry on: 429 (too many requests), 500-599 (server errors), -1 (connection error)
            return httpStatus == 429 || (httpStatus >= 500 && httpStatus < 600) || httpStatus == -1;
        }

        // Generic errors (connection issues)
        if (throwable instanceof java.net.UnknownHostException ||
            throwable instanceof java.net.NoRouteToHostException) {
            return true;
        }

        return false;
    }

    // Getters for configuration visibility
    public int getMaxRetries() {
        return maxRetries;
    }

    public long getInitialBackoffMs() {
        return initialBackoffMs;
    }

    public long getMaxBackoffMs() {
        return maxBackoffMs;
    }

    public double getBackoffMultiplier() {
        return backoffMultiplier;
    }

    public boolean isUseJitter() {
        return useJitter;
    }
}
