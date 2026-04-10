package com.vnova.core.turn.service.speech.output;

import java.util.UUID;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;

import reactor.core.publisher.Mono;

/**
 * Service that intelligently decides whether and how to output speech.
 * 
 * Considers:
 * - User communication preferences (voice vs text)
 * - Request context type (conversational vs background)
 * - Intent criticality (simple query vs confirmation)
 * - Response type (status vs interactive)
 * - Rate limiting status
 * - Conversation history
 */
public interface SpeechOutputDecisionService {

    /**
     * Determine if and how speech output should occur for this request.
     *
     * @param request the voice processing request
     * @param userId the user making the request
     * @return Mono containing the speech output decision analysis
     */
    Mono<SpeechOutputAnalysis> analyzeSpeechOutput(VoiceProcessingRequest request, UUID userId);

    /**
     * Get the decision without full analysis (cached/quick path).
     *
     * @param request the voice processing request
     * @param userId the user making the request
     * @return Mono containing just the decision
     */
    Mono<SpeechOutputDecision> quickDecision(VoiceProcessingRequest request, UUID userId);
}
