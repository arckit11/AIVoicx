package com.vnova.core.turn.service.context;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Service for analyzing and tracking conversation context.
 * Helps system understand user's intent flow and conversation history.
 */
public interface ContextAwarenessService {

    /**
     * Analyze the conversational context for a session.
     * Looks at turn history, intent sequence, and mentioned items.
     *
     * @param sessionId the conversation session ID
     * @param currentRequest the current turn request
     * @param turnNumber the turn number in this conversation
     * @return Mono containing the conversation context
     */
    Mono<ConversationContext> analyzeContext(
            UUID sessionId,
            VoiceProcessingRequest currentRequest,
            int turnNumber
    );

    /**
     * Check if a piece of information should be repeated.
     * Helps avoid repetition by checking if already mentioned.
     *
     * @param sessionId the conversation session ID
     * @param information what's being checked
     * @return Mono with true if should repeat, false if already said
     */
    Mono<Boolean> shouldMentionAgain(UUID sessionId, String information);

    /**
     * Get predicted next user intent based on trajectory.
     * Helps with proactive suggestions.
     *
     * @param sessionId the conversation session ID
     * @return Mono containing predicted intent
     */
    Mono<String> predictNextIntent(UUID sessionId);

    /**
     * Record what was mentioned to the user in this turn.
     * Updates conversation history to track repetition.
     *
     * @param sessionId the conversation session ID
     * @param turnId the turn ID
     * @param mentionedItems items mentioned in response
     * @return Mono completing when recorded
     */
    Mono<Void> recordMentionedItems(UUID sessionId, UUID turnId, String[] mentionedItems);

    /**
     * Record the user's intent for this turn.
     * Builds intent trajectory.
     *
     * @param sessionId the conversation session ID
     * @param turnId the turn ID
     * @param intent the detected intent
     * @return Mono completing when recorded
     */
    Mono<Void> recordUserIntent(UUID sessionId, UUID turnId, String intent);
}
