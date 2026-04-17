package com.vnova.core.turn.service.interruption;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Service for managing user interruptions/barge-in during speech output.
 * Handles detection, graceful stopping, and resumption.
 */
public interface InterruptionService {

    /**
     * Register that user started speaking (barge-in detected).
     *
     * @param sessionId the session ID
     * @param turnId the turn ID
     * @param audioTimestampMs timestamp in audio playback when user spoke
     * @return Mono completing when interrupt is registered
     */
    Mono<Void> registerUserInterruption(UUID sessionId, UUID turnId, long audioTimestampMs);

    /**
     * Stop current TTS playback gracefully.
     *
     * @param sessionId the session ID
     * @param gracefulShutdownMs allow this many ms for graceful stop
     * @return Mono completing when stopped
     */
    Mono<Void> stopSpeaking(UUID sessionId, long gracefulShutdownMs);

    /**
     * Check if user is currently speaking.
     *
     * @param sessionId the session ID
     * @return Mono with true if user is actively speaking
     */
    Mono<Boolean> isUserSpeaking(UUID sessionId);

    /**
     * Get time elapsed in current audio playback.
     *
     * @param sessionId the session ID
     * @return Mono with elapsed time in ms
     */
    Mono<Long> getAudioElapsedTimeMs(UUID sessionId);

    /**
     * Check if an action type can be interrupted.
     * Some critical actions should not allow interruption.
     *
     * @param actionType the action being performed
     * @return Mono with true if interruption is allowed
     */
    Mono<Boolean> canInterrupt(String actionType);

    /**
     * Record interruption event for analytics.
     *
     * @param sessionId the session ID
     * @param turnId the turn ID
     * @param interruptedAtMs audio time when interrupted
     * @param shutdownTimeMs time to graceful shutdown
     * @return Mono completing when recorded
     */
    Mono<Void> recordInterruptionEvent(UUID sessionId, UUID turnId, long interruptedAtMs, long shutdownTimeMs);
}
