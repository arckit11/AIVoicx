package com.vnova.core.turn.service.naturalness;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.service.preferences.UserPreferencesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Implementation of NaturalnessService.
 * Applies linguistic enhancements for natural-sounding speech.
 */
@Service
public class NaturalnessServiceImpl implements NaturalnessService {

    private static final Logger log = LoggerFactory.getLogger(NaturalnessServiceImpl.class);

    private final UserPreferencesService userPreferencesService;
    private static final Pattern SENTENCE_PATTERN = Pattern.compile("([.!?]+\\s+)");

    public NaturalnessServiceImpl(UserPreferencesService userPreferencesService) {
        this.userPreferencesService = userPreferencesService;
    }

    @Override
    public Mono<String> applyNaturalnessFilters(VoiceProcessingRequest request, UUID userId) {
        return userPreferencesService.loadPreferences(userId)
                .flatMap(preferences -> getSuggestedMetadata("CONVERSATIONAL")
                        .flatMap(metadata -> {
                            String text = request.getTranscript().transcriptText();
                            
                            // Apply tone transformation
                            return transformTone(text, metadata.getTone())
                                    // Apply emphasis
                                    .flatMap(toned -> addEmphasis(toned, metadata.getEmphasisLevel()))
                                    // Inject pauses
                                    .flatMap(emphasized -> injectPauses(emphasized, metadata.getPauseAfterSentenceMs()))
                                    .doOnNext(enhanced -> log.debug(
                                            "Naturalness filters applied | userId={} | tone={} | emphasis={}",
                                            userId, metadata.getTone(), metadata.getEmphasisLevel()
                                    ));
                        }));
    }

    @Override
    public Mono<SpeechNaturalnessMetadata> getSuggestedMetadata(String responseType) {
        return Mono.fromCallable(() -> {
            return switch (responseType.toUpperCase()) {
                case "CONFIRMATION" -> SpeechNaturalnessMetadata.builder()
                        .tone(SpeechNaturalnessMetadata.Tone.FORMAL)
                        .style(SpeechNaturalnessMetadata.SpeakingStyle.CONFIRMATION)
                        .pauseAfterSentenceMs(300)
                        .emphasisLevel(0.8f)
                        .naturalnessFactor(0.9f)
                        .build();

                case "LISTING" -> SpeechNaturalnessMetadata.builder()
                        .tone(SpeechNaturalnessMetadata.Tone.NEUTRAL)
                        .style(SpeechNaturalnessMetadata.SpeakingStyle.NARRATIVE)
                        .pauseAfterSentenceMs(200)
                        .emphasisLevel(0.3f)
                        .naturalnessFactor(0.7f)
                        .build();

                case "INSTRUCTIONAL" -> SpeechNaturalnessMetadata.builder()
                        .tone(SpeechNaturalnessMetadata.Tone.FORMAL)
                        .style(SpeechNaturalnessMetadata.SpeakingStyle.INSTRUCTIONAL)
                        .pauseAfterSentenceMs(400)
                        .emphasisLevel(0.6f)
                        .naturalnessFactor(0.85f)
                        .build();

                default -> SpeechNaturalnessMetadata.builder()
                        .tone(SpeechNaturalnessMetadata.Tone.CASUAL)
                        .style(SpeechNaturalnessMetadata.SpeakingStyle.DIALOGUE)
                        .pauseAfterSentenceMs(200)
                        .emphasisLevel(0.5f)
                        .naturalnessFactor(0.8f)
                        .build();
            };
        });
    }

    @Override
    public Mono<String> injectPauses(String text, float pauseMs) {
        return Mono.fromCallable(() -> {
            if (pauseMs <= 0) return text;
            
            // Insert pause markers after sentences
            String pauseMarker = String.format("<pause ms=\"%.0f\"/>", pauseMs);
            String enhanced = SENTENCE_PATTERN.matcher(text).replaceAll("$1" + pauseMarker + " ");
            
            return enhanced;
        });
    }

    @Override
    public Mono<String> addEmphasis(String text, float emphasisLevel) {
        return Mono.fromCallable(() -> {
            if (emphasisLevel <= 0) return text;
            
            // Add emphasis to key terms (simple heuristic)
            String[] keywords = {"important", "critical", "please", "must", "dont", "never", "always"};
            String enhanced = text;
            
            for (String keyword : keywords) {
                String pattern = "(?i)\\b" + keyword + "\\b";
                String replacement = "<emphasis level=\"" + emphasisLevel + "\">" + keyword + "</emphasis>";
                enhanced = enhanced.replaceAll(pattern, replacement);
            }
            
            return enhanced;
        });
    }

    @Override
    public Mono<String> transformTone(String text, SpeechNaturalnessMetadata.Tone tone) {
        return Mono.fromCallable(() -> {
            return switch (tone) {
                case FORMAL -> transformToFormal(text);
                case CASUAL -> transformToCasual(text);
                case FRIENDLY -> transformToFriendly(text);
                case NEUTRAL -> text;
            };
        });
    }

    @Override
    public Mono<String> optimizeForStyle(String text, SpeechNaturalnessMetadata.SpeakingStyle style) {
        return Mono.fromCallable(() -> {
            return switch (style) {
                case CONFIRMATION -> abbreviateForConfirmation(text);
                case INSTRUCTIONAL -> formatAsInstructions(text);
                case NARRATIVE -> text;
                case DIALOGUE -> formatAsDialogue(text);
            };
        });
    }

    /**
     * Transform text to formal tone.
     */
    private String transformToFormal(String text) {
        return text
                .replaceAll("(?i)\\byou\\b", "you")
                .replaceAll("(?i)\\bwanna\\b", "would like to")
                .replaceAll("(?i)\\bgotta\\b", "must")
                .replaceAll("(?i)\\bcuz\\b", "because")
                .replaceAll("(?i)\\bkinda\\b", "somewhat");
    }

    /**
     * Transform text to casual tone.
     */
    private String transformToCasual(String text) {
        return text
                .replaceAll("(?i)\\bwould like to\\b", "wanna")
                .replaceAll("(?i)\\bmust\\b", "gotta")
                .replaceAll("(?i)\\bbecause\\b", "cuz")
                .replaceAll("(?i)\\bplease\\b", "");  // Drop formal "please" in casual
    }

    /**
     * Transform text to friendly tone.
     */
    private String transformToFriendly(String text) {
        return "Hey! " + text
                .replaceAll("(?i)\\bplease\\b", "please")
                .replaceAll("(?i)\\bthank you\\b", "thanks a lot");
    }

    /**
     * Abbreviate for confirmation responses.
     */
    private String abbreviateForConfirmation(String text) {
        // Keep only first sentence for confirmations
        int firstPeriod = text.indexOf('.');
        if (firstPeriod > 0) {
            return text.substring(0, firstPeriod + 1);
        }
        return text;
    }

    /**
     * Format as step-by-step instructions.
     */
    private String formatAsInstructions(String text) {
        return text
                .replaceAll("(?i)\\b(?:first|step 1)\\b", "First,")
                .replaceAll("(?i)\\b(?:second|step 2)\\b", "Next,")
                .replaceAll("(?i)\\b(?:third|step 3)\\b", "Then,")
                .replaceAll("(?i)\\b(?:finally|last)\\b", "Finally,");
    }

    /**
     * Format as conversational dialogue.
     */
    private String formatAsDialogue(String text) {
        // Add conversational connectors
        if (!text.startsWith("Well ") && !text.startsWith("So ")) {
            return "So... " + text;
        }
        return text;
    }
}
