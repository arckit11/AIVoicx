package com.vnova.core.turn.service.confirmation;

import java.time.Duration;
import java.util.UUID;

import reactor.core.publisher.Mono;

/**
 * Service for managing action confirmations.
 * Determines if an action requires confirmation and handles the confirmation workflow.
 */
public interface ActionConfirmationService {

    /**
     * Classify an action to determine criticality and confirmation requirements.
     *
     * @param actionType the type of action (e.g., "DELETE_ACCOUNT", "CHECKOUT_PAYMENT")
     * @param actionTarget the target of the action (e.g., account ID, order ID)
     * @param actionDetails additional context about the action
     * @return Mono containing the criticality level
     */
    Mono<CriticalityLevel> classifyAction(
            String actionType,
            String actionTarget,
            java.util.Map<String, Object> actionDetails
    );

    /**
     * Check if this specific action requires confirmation.
     *
     * @param actionType the type of action
     * @param userId the user performing the action
     * @param actionDetails the action details
     * @return Mono with true if confirmation is required
     */
    Mono<Boolean> requiresConfirmation(
            String actionType,
            UUID userId,
            java.util.Map<String, Object> actionDetails
    );

    /**
     * Generate a confirmation prompt for the user.
     *
     * @param actionType the type of action
     * @param actionTarget what is being acted upon
     * @param actionDetails details about the action
     * @return Mono containing the confirmation prompt text
     */
    Mono<String> generateConfirmationPrompt(
            String actionType,
            String actionTarget,
            java.util.Map<String, Object> actionDetails
    );

    /**
     * Create and store a confirmation request.
     *
     * @param userId the user being asked for confirmation
     * @param actionType the type of action
     * @param actionTarget the target of the action
     * @param confirmationPrompt the prompt to show the user
     * @return Mono containing the created confirmation request
     */
    Mono<ConfirmationRequest> createConfirmationRequest(
            UUID userId,
            String actionType,
            String actionTarget,
            String confirmationPrompt
    );

    /**
     * Wait for user confirmation response.
     *
     * @param confirmationId the confirmation request ID
     * @param timeout how long to wait for response
     * @return Mono containing the confirmation result
     */
    Mono<ConfirmationResult> awaitConfirmation(UUID confirmationId, Duration timeout);

    /**
     * Record a user's confirmation response.
     *
     * @param confirmationId the confirmation request ID
     * @param approved whether the user approved the action
     * @param userResponse the user's actual response text
     * @return Mono completing when response is recorded
     */
    Mono<ConfirmationResult> recordConfirmationResponse(
            UUID confirmationId,
            boolean approved,
            String userResponse
    );

    /**
     * Cancel a pending confirmation request.
     *
     * @param confirmationId the confirmation request ID
     * @return Mono completing when cancelled
     */
    Mono<Void> cancelConfirmation(UUID confirmationId);
}
