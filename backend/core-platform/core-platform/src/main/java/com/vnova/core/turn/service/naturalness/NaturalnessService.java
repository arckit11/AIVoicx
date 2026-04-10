package com.vnova.core.turn.service.naturalness;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Service for enhancing speech naturalness.
 * Applies tone, pacing, emphasis controls to responses.
 */
public interface NaturalnessService {

    /**
     * Apply naturalness filters to response text.
     * Injects pauses, emphasis markers, etc.
     *
     * @param request the voice processing request
     * @param userId the user ID for preference lookup
     * @return Mono containing the enhanced response text
     */
    Mono<String> applyNaturalnessFilters(VoiceProcessingRequest request, UUID userId);

    /**
     * Get suggested naturalness metadata for a response type.
     *
     * @param responseType type of response (CONVERSATIONAL, CONFIRMATION, LISTING, etc.)
     * @return Mono containing appropriate naturalness metadata
     */
    Mono<SpeechNaturalnessMetadata> getSuggestedMetadata(String responseType);

    /**
     * Enhance text with pause markers between sentences.
     * Makes speech less robotic.
     *
     * @param text the original text
     * @param pauseMs milliseconds to pause
     * @return Mono containing text with pause markers
     */
    Mono<String> injectPauses(String text, float pauseMs);

    /**
     * Add emphasis markers to important words.
     *
     * @param text the original text
     * @param emphasisLevel 0.0 to 1.0
     * @return Mono containing text with emphasis markers
     */
    Mono<String> addEmphasis(String text, float emphasisLevel);

    /**
     * Apply tone transformation to text.
     * Rephrase to match desired tone (formal, casual, etc.).
     *
     * @param text the original text
     * @param tone the target tone
     * @return Mono containing tone-adjusted text
     */
    Mono<String> transformTone(String text, SpeechNaturalnessMetadata.Tone tone);

    /**
     * Optimize text length for given speaking style.
     * May abbreviate or expand depending on style.
     *
     * @param text the original text
     * @param style the target speaking style
     * @return Mono containing optimized text
     */
    Mono<String> optimizeForStyle(String text, SpeechNaturalnessMetadata.SpeakingStyle style);
}
