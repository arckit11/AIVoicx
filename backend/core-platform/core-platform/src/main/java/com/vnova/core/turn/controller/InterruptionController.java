package com.vnova.core.turn.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import com.vnova.core.api.dto.ApiResponse;
import com.vnova.core.turn.dto.InterruptionRequest;
import com.vnova.core.turn.service.interruption.InterruptionService;

import jakarta.validation.Valid;
import java.util.UUID;

/**
 * REST API Controller for handling user interruptions during voice conversations.
 * 
 * Barge-in (interruption) is a key feature of natural voice conversations where:
 * - User can speak while the system is still speaking
 * - Frontend detects speech start and pauses audio playback
 * - Backend receives interruption notification and stops TTS synthesis
 * - New input is processed immediately
 */
@RestController
@RequestMapping("/v1/sessions")
public class InterruptionController {

    private static final Logger log = LoggerFactory.getLogger(InterruptionController.class);

    private final InterruptionService interruptionService;

    public InterruptionController(InterruptionService interruptionService) {
        this.interruptionService = interruptionService;
    }

    /**
     * Register a user interruption for a specific session and turn.
     *
     * Barge-in Flow:
     * 1. Frontend: User starts speaking while audio is playing
     * 2. Frontend: Web Speech API onstart event fires
     * 3. Frontend: Pauses audio element
     * 4. Frontend: Calls this endpoint with sessionId and turnId
     * 5. Backend: Registers interruption event
     * 6. Backend: TextToSpeechStage checks for interruption and skips synthesis
     * 7. Backend: Listener detects interruption and stops TTS provider
     * 8. Frontend: Starts capturing new user input
     * 9. Result: Seamless turn-taking like natural conversation
     *
     * @param sessionId the session UUID
     * @param turnId the turn UUID being interrupted
     * @param request interruption details
     * @param correlationId optional correlation ID for request tracing
     * @return 202 Accepted with success response
     */
    @PostMapping("/{sessionId}/interrupt/{turnId}")
    public Mono<ResponseEntity<ApiResponse<InterruptionResponse>>> registerInterruption(
            @PathVariable UUID sessionId,
            @PathVariable UUID turnId,
            @Valid @RequestBody InterruptionRequest request,
            @org.springframework.web.bind.annotation.RequestHeader(value = "X-Correlation-ID", required = false) UUID correlationId) {

        UUID effectiveCorrelationId = correlationId != null ? correlationId : UUID.randomUUID();

        return interruptionService.registerUserInterruption(sessionId, turnId, System.currentTimeMillis())
                .doOnSuccess(v -> {
                    log.info("Interruption registered | sessionId={} | turnId={} | reason={} | correlationId={}",
                    sessionId, turnId, request.reason(), effectiveCorrelationId);
                })
                .doOnError(error -> {
                    log.warn("Failed to register interruption | sessionId={} | turnId={} | error={}",
                            sessionId, turnId, error.getMessage());
                })
                .map(v -> {
                    InterruptionResponse response = new InterruptionResponse(
                            sessionId,
                            turnId,
                            "Interruption registered successfully",
                            java.time.Instant.now()
                    );
                        return ResponseEntity.accepted().body(ApiResponse.success(response, effectiveCorrelationId));
                })
                .onErrorResume(error -> {
                    // Even if interruption registration fails, return success to prevent frontend errors
                    // The conversation will continue, just without barge-in benefits
                    InterruptionResponse response = new InterruptionResponse(
                            sessionId,
                            turnId,
                            "Interruption event logged (processing may continue)",
                            java.time.Instant.now()
                    );
                        return Mono.just(ResponseEntity.accepted().body(ApiResponse.success(response, effectiveCorrelationId)));
                });
    }

    /**
     * Check if a session has active interruption state.
     * 
     * Used by TextToSpeechStage to determine if synthesis should proceed.
     *
     * @param sessionId the session UUID
     * @param correlationId optional correlation ID for request tracing
     * @return 200 OK with interruption status
     */
    @PostMapping("/{sessionId}/interruption-status")
    public Mono<ResponseEntity<ApiResponse<InterruptionStatusResponse>>> checkInterruptionStatus(
            @PathVariable UUID sessionId,
            @org.springframework.web.bind.annotation.RequestHeader(value = "X-Correlation-ID", required = false) UUID correlationId) {

        UUID effectiveCorrelationId = correlationId != null ? correlationId : UUID.randomUUID();

        return interruptionService.isUserSpeaking(sessionId)
                .map(isInterrupted -> {
                    InterruptionStatusResponse response = new InterruptionStatusResponse(
                            sessionId,
                            isInterrupted
                    );
                return ResponseEntity.ok(ApiResponse.success(response, effectiveCorrelationId));
                })
                .onErrorResume(error -> {
                    // If check fails, assume no interruption to proceed safely
                    InterruptionStatusResponse response = new InterruptionStatusResponse(
                            sessionId,
                            false
                    );
                        return Mono.just(ResponseEntity.ok(ApiResponse.success(response, effectiveCorrelationId)));
                });
    }

    /**
     * DTO for interruption registration response.
     */
    public static class InterruptionResponse {
        private final UUID sessionId;
        private final UUID turnId;
        private final String message;
        private final java.time.Instant timestamp;

        public InterruptionResponse(UUID sessionId, UUID turnId, String message, java.time.Instant timestamp) {
            this.sessionId = sessionId;
            this.turnId = turnId;
            this.message = message;
            this.timestamp = timestamp;
        }

        public UUID getSessionId() { return sessionId; }
        public UUID getTurnId() { return turnId; }
        public String getMessage() { return message; }
        public java.time.Instant getTimestamp() { return timestamp; }
    }

    /**
     * DTO for interruption status response.
     */
    public static class InterruptionStatusResponse {
        private final UUID sessionId;
        private final boolean interrupted;

        public InterruptionStatusResponse(UUID sessionId, boolean interrupted) {
            this.sessionId = sessionId;
            this.interrupted = interrupted;
        }

        public UUID getSessionId() { return sessionId; }
        public boolean isInterrupted() { return interrupted; }
    }
}
