package com.vnova.core.turn.service.clarification;

import java.util.UUID;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;

import reactor.core.publisher.Mono;

/**
 * Service for generating and handling clarification requests.
 * Used when user input is ambiguous or incomplete.
 */
public interface ClarificationGenerator {

    /**
     * Generate a clarification prompt for ambiguous input.
     *
     * @param ambiguityDescription description of what's ambiguous
     * @param suggestedIntents list of possible intents the user might have meant
     * @return Mono containing the clarification prompt text
     */
    Mono<String> generateClarificationPrompt(
            String ambiguityDescription,
            String[] suggestedIntents
    );

    /**
     * Create and store a clarification request.
     *
     * @param userId the user being asked for clarification
     * @param ambiguityDescription what was ambiguous
     * @param clarificationPrompt the prompt text
     * @param suggestedOptions the suggested options
     * @return Mono containing the created clarification request
     */
    Mono<ClarificationRequest> createClarificationRequest(
            UUID userId,
            String ambiguityDescription,
            String clarificationPrompt,
            String[] suggestedOptions
    );

    /**
     * Wait for user's clarification response.
     *
     * @param clarificationId the clarification request ID
     * @param timeoutMs how long to wait for response
     * @return Mono containing the clarification result
     */
    Mono<ClarificationResult> awaitClarification(UUID clarificationId, long timeoutMs);

    /**
     * Record a user's clarification response.
     *
     * @param clarificationId the clarification request ID
     * @param userSelection what the user selected/said
     * @return Mono containing the clarification result
     */
    Mono<ClarificationResult> recordClarificationResponse(UUID clarificationId, String userSelection);

    /**
     * Cancel a pending clarification request.
     *
     * @param clarificationId the clarification request ID
     * @return Mono completing when cancelled
     */
    Mono<Void> cancelClarification(UUID clarificationId);

    /**
     * Check if a request's input is ambiguous.
     *
     * @param request the voice processing request
     * @return Mono with true if ambiguous
     */
    Mono<Boolean> isAmbiguous(VoiceProcessingRequest request);
}
