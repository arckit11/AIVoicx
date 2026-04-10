package com.vnova.core.turn.service.speech.output;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.service.TtsRateLimiter;
import com.vnova.core.turn.service.preferences.UserPreferencesService;
import com.vnova.core.turn.service.preferences.UserSpeechPreferences;

import reactor.core.publisher.Mono;

/**
 * Implementation of SpeechOutputDecisionService.
 * Analyzes context and user preferences to intelligently decide speech output strategy.
 */
@Service
public class SpeechOutputDecisionServiceImpl implements SpeechOutputDecisionService {

    private static final Logger log = LoggerFactory.getLogger(SpeechOutputDecisionServiceImpl.class);

    private final UserPreferencesService userPreferencesService;
    private final TtsRateLimiter rateLimiter;

    public SpeechOutputDecisionServiceImpl(
            UserPreferencesService userPreferencesService,
            TtsRateLimiter rateLimiter
    ) {
        this.userPreferencesService = userPreferencesService;
        this.rateLimiter = rateLimiter;
    }

    @Override
    public Mono<SpeechOutputAnalysis> analyzeSpeechOutput(VoiceProcessingRequest request, UUID userId) {
        long startNs = System.nanoTime();

        return userPreferencesService.loadPreferences(userId)
                .flatMap(preferences -> {
                    Set<String> reasons = new HashSet<>();
                    StringBuilder reasonText = new StringBuilder();
                    boolean contextAware = false;
                    boolean userPrefApplied = false;

                    // Check 1: Is speech enabled for this user?
                    if (!preferences.isSpeechEnabled()) {
                        reasons.add("SPEECH_DISABLED");
                        reasonText.append("Speech output disabled by user. ");
                        userPrefApplied = true;
                        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
                        return Mono.just(SpeechOutputAnalysis.builder()
                                .decision(SpeechOutputDecision.TEXT_ONLY)
                                .reasons(reasons)
                                .reasonText(reasonText.toString())
                                .analysisTimeMs(elapsedMs)
                                .contextAware(contextAware)
                                .userPreferenceApplied(userPrefApplied)
                                .build());
                    }

                    // Check 2: Is user rate-limited?
                    String sessionId = request.getSessionId().toString();
                    if (!rateLimiter.allowRequest(sessionId)) {
                        long availableTokens = rateLimiter.getAvailableTokens(sessionId);
                        reasons.add("RATE_LIMITED");
                        reasonText.append(String.format("TTS rate limit exceeded (available tokens: %d). ", availableTokens));
                        userPrefApplied = false;
                        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
                        return Mono.just(SpeechOutputAnalysis.builder()
                                .decision(SpeechOutputDecision.TEXT_ONLY)
                                .reasons(reasons)
                                .reasonText(reasonText.toString())
                                .analysisTimeMs(elapsedMs)
                                .contextAware(contextAware)
                                .userPreferenceApplied(userPrefApplied)
                                .build());
                    }

                    // Check 3: Is there actual content to synthesize?
                    if (request.getTranscript() == null || request.getTranscript().transcriptText().isEmpty()) {
                        reasons.add("NO_CONTENT");
                        reasonText.append("No transcript content to synthesize. ");
                        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
                        return Mono.just(SpeechOutputAnalysis.builder()
                                .decision(SpeechOutputDecision.SILENT_PROCESS)
                                .reasons(reasons)
                                .reasonText(reasonText.toString())
                                .analysisTimeMs(elapsedMs)
                                .contextAware(contextAware)
                                .userPreferenceApplied(userPrefApplied)
                                .build());
                    }

                    // Check 4: User mode preference
                    UserSpeechPreferences.SpeechMode mode = preferences.getMode();
                    if (mode == UserSpeechPreferences.SpeechMode.TEXT_ONLY) {
                        reasons.add("USER_MODE_TEXT_ONLY");
                        reasonText.append("User mode configured for text-only. ");
                        userPrefApplied = true;
                        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
                        return Mono.just(SpeechOutputAnalysis.builder()
                                .decision(SpeechOutputDecision.TEXT_ONLY)
                                .reasons(reasons)
                                .reasonText(reasonText.toString())
                                .analysisTimeMs(elapsedMs)
                                .contextAware(contextAware)
                                .userPreferenceApplied(userPrefApplied)
                                .build());
                    }

                    // Check 5: Check for background/batch operations  
                    if (isBackgroundOperation(request)) {
                        reasons.add("BACKGROUND_OPERATION");
                        reasonText.append("Background/batch operation detected. ");
                        contextAware = true;
                        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
                        return Mono.just(SpeechOutputAnalysis.builder()
                                .decision(SpeechOutputDecision.SILENT_PROCESS)
                                .reasons(reasons)
                                .reasonText(reasonText.toString())
                                .analysisTimeMs(elapsedMs)
                                .contextAware(contextAware)
                                .userPreferenceApplied(userPrefApplied)
                                .build());
                    }

                    // Check 6: Analyze response type for optimization
                    String contentType = determineResponseType(request);
                    if ("CONFIRMATION".equals(contentType)) {
                        reasons.add("CONFIRMATION_REQUEST");
                        reasonText.append("Confirmation prompt detected. ");
                        contextAware = true;
                        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
                        return Mono.just(SpeechOutputAnalysis.builder()
                                .decision(SpeechOutputDecision.VOICE_CONFIRM_ONLY)
                                .reasons(reasons)
                                .reasonText(reasonText.toString())
                                .analysisTimeMs(elapsedMs)
                                .contextAware(contextAware)
                                .userPreferenceApplied(userPrefApplied)
                                .build());
                    }

                    // Check 7: Check for long responses that should be summarized
                    String transcript = request.getTranscript().transcriptText();
                    if (transcript.length() > 1000 && preferences.isSummarizeListings()) {
                        reasons.add("LONG_RESPONSE");
                        reasonText.append("Long response detected - summarizing. ");
                        contextAware = true;
                        userPrefApplied = true;
                        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
                        return Mono.just(SpeechOutputAnalysis.builder()
                                .decision(SpeechOutputDecision.SYNTHESIZE_SUMMARY)
                                .reasons(reasons)
                                .reasonText(reasonText.toString())
                                .analysisTimeMs(elapsedMs)
                                .contextAware(contextAware)
                                .userPreferenceApplied(userPrefApplied)
                                .build());
                    }

                    // Default: Full synthesis
                    reasons.add("DEFAULT");
                    reasonText.append("Using default full synthesis. ");
                    long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
                    return Mono.just(SpeechOutputAnalysis.builder()
                            .decision(SpeechOutputDecision.SYNTHESIZE_FULL)
                            .reasons(reasons)
                            .reasonText(reasonText.toString())
                            .analysisTimeMs(elapsedMs)
                            .contextAware(contextAware)
                            .userPreferenceApplied(userPrefApplied)
                            .build());
                })
                .doOnNext(analysis -> 
                    log.info("Speech output decision analyzed | userId={} | decision={} | reasons={} | analysisMs={}",
                            userId, analysis.getDecision(), analysis.getReasons(), analysis.getAnalysisTimeMs())
                );
    }

    @Override
    public Mono<SpeechOutputDecision> quickDecision(VoiceProcessingRequest request, UUID userId) {
        return analyzeSpeechOutput(request, userId).map(SpeechOutputAnalysis::getDecision);
    }

    /**
     * Determine if this is a background/batch operation.
     */
    private boolean isBackgroundOperation(VoiceProcessingRequest request) {
        Object isBackground = request.getMetadata().get("isBackground");
        return isBackground instanceof Boolean && (boolean) isBackground;
    }

    /**
     * Determine the type of response being generated.
     */
    private String determineResponseType(VoiceProcessingRequest request) {
        Object type = request.getMetadata().get("responseType");
        return type != null ? type.toString() : "NORMAL";
    }
}
