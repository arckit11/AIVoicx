package com.vnova.core.turn.service.recovery;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Service for handling TTS errors and implementing recovery strategies.
 * Provides fallbacks, retries, and user notifications.
 */
public interface ErrorRecoveryService {

    /**
     * Handle a TTS synthesis error with recovery strategy.
     * Attempts fallback providers or cached audio.
     *
     * @param request the voice processing request
     * @param error the original error
     * @return Mono containing fallback audio path, or empty if no fallback available
     */
    Mono<String> handleSynthesisError(VoiceProcessingRequest request, Throwable error);

    /**
     * Determine if this error is retryable.
     *
     * @param error the error to check
     * @return Mono with true if error can be retried
     */
    Mono<Boolean> isRetryable(Throwable error);

    /**
     * Get recovery hint for user notification.
     *
     * @param error the error that occurred
     * @return Mono containing user-friendly recovery message
     */
    Mono<String> getRecoveryHint(Throwable error);

    /**
     * Generate a fallback text response when audio fails.
     *
     * @param requestText the original response text
     * @param error the error that occurred
     * @return Mono containing fallback text to show user
     */
    Mono<String> generateFallbackText(String requestText, Throwable error);

    /**
     * Record error for analytics and monitoring.
     *
     * @param turnId the turn ID
     * @param error the error that occurred
     * @param recovered whether recovery was successful
     * @return Mono completing when recorded
     */
    Mono<Void> recordErrorEvent(UUID turnId, Throwable error, boolean recovered);

    /**
     * Attempt to use a cached pre-recorded response.
     *
     * @param intent the user intent (e.g., "CONFIRMATION")
     * @return Mono containing cached audio path, or empty if not found
     */
    Mono<String> attemptCachedResponse(String intent);
}
