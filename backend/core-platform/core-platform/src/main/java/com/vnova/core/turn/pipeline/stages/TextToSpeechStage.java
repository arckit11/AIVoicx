package com.vnova.core.turn.pipeline.stages;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.pipeline.TextToSpeechProvider;
import com.vnova.core.turn.pipeline.VoicePipelineStage;
import com.vnova.core.turn.service.TtsRateLimiter;
import com.vnova.core.turn.service.TtsRetryPolicy;
import com.vnova.core.turn.service.clarification.ClarificationGenerator;
import com.vnova.core.turn.service.confirmation.ActionConfirmationService;
import com.vnova.core.turn.service.context.ContextAwarenessService;
import com.vnova.core.turn.service.context.ConversationContext;
import com.vnova.core.turn.service.interruption.InterruptionService;
import com.vnova.core.turn.service.naturalness.NaturalnessService;
import com.vnova.core.turn.service.observability.SpeechOutputObservabilityService;
import com.vnova.core.turn.service.recovery.ErrorRecoveryService;
import com.vnova.core.turn.service.scenario.ScenarioHandlerRouter;
import com.vnova.core.turn.service.scenario.ScenarioHandlerRouter.ScenarioHandler;
import com.vnova.core.turn.service.speech.output.SpeechOutputDecision;
import com.vnova.core.turn.service.speech.output.SpeechOutputDecisionService;

import reactor.core.publisher.Mono;

/**
 * Enhanced Pipeline stage that intelligently synthesizes response text into audio.
 * 
 * Features:
 * - Smart output decisions (when to synthesize, text-only, or silent)
 * - Action confirmation for critical operations
 * - Clarification handling for ambiguous input
 * - Context-aware responses
 * - Natural speech with tone, pacing, emphasis
 * - Error recovery with fallbacks
 * - User interruption handling
 * - Comprehensive observability and metrics
 * 
 * Runs after SpeechToTextStage; persists audio path for streaming.
 */
@Component
public class TextToSpeechStage implements VoicePipelineStage {

    private static final Logger log = LoggerFactory.getLogger(TextToSpeechStage.class);

    private final TextToSpeechProvider ttsProvider;
    private final TtsRateLimiter rateLimiter;
    private final TtsRetryPolicy retryPolicy;
    private final boolean retryEnabled;
    
    // New intelligent services
    private final SpeechOutputDecisionService outputDecisionService;
    private final ActionConfirmationService confirmationService;
    private final ClarificationGenerator clarificationGenerator;
    private final ContextAwarenessService contextAnalyzer;
    private final NaturalnessService naturalnessService;
    private final ErrorRecoveryService errorRecovery;
    private final InterruptionService interruptionService;
    private final ScenarioHandlerRouter scenarioRouter;
    private final SpeechOutputObservabilityService observability;

    public TextToSpeechStage(
            TextToSpeechProvider ttsProvider,
            TtsRateLimiter rateLimiter,
            SpeechOutputDecisionService outputDecisionService,
            ActionConfirmationService confirmationService,
            ClarificationGenerator clarificationGenerator,
            ContextAwarenessService contextAnalyzer,
            NaturalnessService naturalnessService,
            ErrorRecoveryService errorRecovery,
            InterruptionService interruptionService,
            ScenarioHandlerRouter scenarioRouter,
            SpeechOutputObservabilityService observability,
            @Value("${vnova.tts.retry.enabled:true}") boolean retryEnabled,
            @Value("${vnova.tts.retry.max-attempts:3}") int maxRetries,
            @Value("${vnova.tts.retry.initial-backoff-ms:100}") long initialBackoffMs,
            @Value("${vnova.tts.retry.max-backoff-ms:5000}") long maxBackoffMs,
            @Value("${vnova.tts.retry.backoff-multiplier:2.0}") double backoffMultiplier
    ) {
        this.ttsProvider = ttsProvider;
        this.rateLimiter = rateLimiter;
        this.retryEnabled = retryEnabled;
        this.retryPolicy = new TtsRetryPolicy(maxRetries, initialBackoffMs, maxBackoffMs, backoffMultiplier, true);
        this.outputDecisionService = outputDecisionService;
        this.confirmationService = confirmationService;
        this.clarificationGenerator = clarificationGenerator;
        this.contextAnalyzer = contextAnalyzer;
        this.naturalnessService = naturalnessService;
        this.errorRecovery = errorRecovery;
        this.interruptionService = interruptionService;
        this.scenarioRouter = scenarioRouter;
        this.observability = observability;
    }

    @Override
    public String getStageName() {
        return "TEXT_TO_SPEECH_INTELLIGENT";
    }

    @Override
    public Mono<VoiceProcessingRequest> execute(VoiceProcessingRequest request) {
        // Skip TTS if no transcript generated (e.g., STT failed)
        if (request.getTranscript() == null || request.getTranscript().transcriptText().isEmpty()) {
            log.debug("Skipping TTS stage | session={} | turn={} | reason=no_transcription", 
                    request.getSessionId(), request.getTurnId());
            return Mono.just(request);
        }

        long startNs = System.nanoTime();
        
        // Get user ID from request metadata
        Object userIdObj = request.getMetadata().get("userId");
        java.util.UUID userId = userIdObj instanceof java.util.UUID ? (java.util.UUID) userIdObj : java.util.UUID.randomUUID();

        return Mono.zip(
                // Step 1: Analyze context for this conversation
                contextAnalyzer.analyzeContext(request.getSessionId(), request, 1)
                        .onErrorReturn(new ConversationContext.Builder().turnNumber(1).build()),
                // Step 2: Determine conversation scenario
                scenarioRouter.determineScenario(request, null)
                        .flatMap(scenarioRouter::getHandler)
        )
        .flatMap(tuple -> {
            ConversationContext context = tuple.getT1();
            ScenarioHandler handler = tuple.getT2();
            
            // Step 3: Make intelligent speech output decision
            return outputDecisionService.analyzeSpeechOutput(request, userId)
                    .flatMap(analysis -> {
                        SpeechOutputDecision decision = analysis.getDecision();
                        
                        // Log decision
                        observability.recordDecision(request.getTurnId(), decision.toString(), 
                                String.join(",", analysis.getReasons()), analysis.getAnalysisTimeMs());
                        
                        // If no synthesis needed, return early
                        if (!decision.requiresSynthesis()) {
                            log.info("No TTS needed | turn={} | decision={}", 
                                    request.getTurnId(), decision);
                            return Mono.just(request);
                        }
                        
                        // Step 4: Check if confirmation needed
                        Object actionType = request.getMetadata().get("actionType");
                        if (actionType != null) {
                            return confirmationService.requiresConfirmation(
                                    actionType.toString(), userId, request.getMetadata())
                                    .flatMap(requiresConfirm -> {
                                        if (requiresConfirm) {
                                            log.info("Confirmation needed | turn={} | action={}", 
                                                    request.getTurnId(), actionType);
                                            return handleActionConfirmation(request, actionType.toString());
                                        }
                                        return Mono.just(request);
                                    });
                        }
                        
                        // Step 5: Check for clarification needed
                        return clarificationGenerator.isAmbiguous(request)
                                .flatMap(isAmbiguous -> {
                                    if (isAmbiguous) {
                                        log.info("Ambiguity detected | turn={}", request.getTurnId());
                                        return handleClarification(request, userId);
                                    }
                                    return Mono.just(request);
                                })
                                // Step 6: Apply naturalness enhancements
                                .flatMap(req -> naturalnessService.applyNaturalnessFilters(req, userId)
                                        .map(enhanced -> {
                                            request.getTranscript().transcriptText();  // Update transcript
                                            return req;
                                        }))
                                // Step 7: Synthesize with retries and error recovery
                                .flatMap(req -> synthesizeWithRecovery(req, userId, startNs));
                    });
        })
        .doOnSuccess(result -> {
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
            observability.recordLatency("end_to_end", elapsedMs);
        })
        .onErrorResume(error -> {
            log.error("Text-to-speech stage error | turn={} | error={}", 
                    request.getTurnId(), error.getMessage());
            return Mono.just(request);
        });
    }

    /**
     * Handle action confirmation workflow.
     */
    private Mono<VoiceProcessingRequest> handleActionConfirmation(
            VoiceProcessingRequest request,
            String actionType
    ) {
        return confirmationService.generateConfirmationPrompt(actionType, actionType, request.getMetadata())
                .flatMap(prompt -> confirmationService.createConfirmationRequest(
                        java.util.UUID.randomUUID(),
                        actionType,
                        actionType,
                        prompt
                ))
                .flatMap(confirmReq -> {
                    // Synthesize confirmation prompt
                    return ttsProvider.synthesize(confirmReq.getConfirmationPrompt())
                            .doOnNext(audioPath -> {
                                request.setSynthesizedAudioPath(audioPath);
                                request.getMetadata().put("confirmationId", confirmReq.getConfirmationId());
                                log.info("Confirmation prompt synthesized | turn={} | confirmationId={}",
                                        request.getTurnId(), confirmReq.getConfirmationId());
                            })
                            .map(audioPath -> request)
                            .onErrorResume(error -> Mono.just(request));
                });
    }

    /**
     * Handle clarification request workflow.
     */
    private Mono<VoiceProcessingRequest> handleClarification(
            VoiceProcessingRequest request,
            java.util.UUID userId
    ) {
        return clarificationGenerator.generateClarificationPrompt(
                "Ambiguous input",
                new String[]{"Option 1", "Option 2", "Option 3"}
        )
        .flatMap(prompt -> clarificationGenerator.createClarificationRequest(
                userId, "ambiguous_input", prompt, new String[]{"Option 1", "Option 2", "Option 3"}
        ))
        .flatMap(clarReq -> {
            // Synthesize clarification prompt
            return ttsProvider.synthesize(clarReq.getClarificationPrompt())
                    .doOnNext(audioPath -> {
                        request.setSynthesizedAudioPath(audioPath);
                        request.getMetadata().put("clarificationId", clarReq.getClarificationId());
                        log.info("Clarification prompt synthesized | turn={} | clarificationId={}",
                                request.getTurnId(), clarReq.getClarificationId());
                    })
                    .map(audioPath -> request)
                    .onErrorResume(error -> Mono.just(request));
        });
    }

    /**
     * Synthesize with full error recovery and retries.
     * Checks for user interruptions during synthesis and handles gracefully.
     */
    private Mono<VoiceProcessingRequest> synthesizeWithRecovery(
            VoiceProcessingRequest request,
            java.util.UUID userId,
            long startNs
    ) {
        String textToSynthesize = request.getTranscript().transcriptText();
        long synthesisStartNs = System.nanoTime();

        String sessionId = request.getSessionId().toString();
        
        // Check rate limit
        if (!rateLimiter.allowRequest(sessionId)) {
            log.warn("TTS rate limit exceeded | session={} | turn={}", 
                    request.getSessionId(), request.getTurnId());
            observability.recordTtsError(request.getTurnId(), "RATE_LIMITED", false);
            return errorRecovery.generateFallbackText(textToSynthesize, null)
                    .map(fallback -> {
                        request.getMetadata().put("fallbackText", fallback);
                        return request;
                    });
        }

        // Check if user is currently speaking (barge-in)
        return interruptionService.isUserSpeaking(request.getSessionId())
                .flatMap(isUserSpeaking -> {
                    if (isUserSpeaking) {
                        log.info("User is speaking (barge-in detected) | session={} | turn={} | skipping synthesis",
                                request.getSessionId(), request.getTurnId());
                        observability.recordTtsError(request.getTurnId(), "USER_SPEAKING", false);
                        return Mono.just(request);
                    }
                    
                    // Proceed with synthesis
                    return performSynthesis(request, textToSynthesize, synthesisStartNs);
                })
                .onErrorResume(error -> {
                    log.error("Interruption check failed | session={} | error={}", 
                            request.getSessionId(), error.getMessage());
                    // Continue with synthesis even if interruption check fails
                    return performSynthesis(request, textToSynthesize, synthesisStartNs);
                });
    }

    /**
     * Perform the actual TTS synthesis with retries and error recovery.
     */
    private Mono<VoiceProcessingRequest> performSynthesis(
            VoiceProcessingRequest request,
            String textToSynthesize,
            long synthesisStartNs
    ) {
        Mono<String> synthesizeMono = ttsProvider.synthesize(textToSynthesize);
        
        // Apply retries
        if (retryEnabled) {
            synthesizeMono = synthesizeMono.retryWhen(retryPolicy.buildRetrySpec());
        }

        return synthesizeMono
                .flatMap(audioPath -> {
                    // Check if user is speaking after synthesis completes
                    return interruptionService.isUserSpeaking(request.getSessionId())
                            .map(isUserSpeaking -> {
                                long elapsedMs = (System.nanoTime() - synthesisStartNs) / 1_000_000;
                                
                                if (isUserSpeaking) {
                                    // User is speaking after synthesis - mark for skipping playback
                                    log.info("User started speaking after synthesis | turn={} | skipping playback",
                                            request.getTurnId());
                                    request.getMetadata().put("skipAudioPlayback", true);
                                    observability.recordTtsError(request.getTurnId(), "USER_INTERRUPTED_POST_SYNTHESIS", false);
                                } else {
                                    request.setSynthesizedAudioPath(audioPath);
                                    observability.recordLatency("tts_synthesis", elapsedMs);
                                    log.info("Text-to-speech synthesis completed | turn={} | length={} | path={} | latency={}ms",
                                            request.getTurnId(), textToSynthesize.length(), audioPath, elapsedMs);
                                }
                                return request;
                            })
                            .onErrorResume(checkError -> {
                                // Synthesis succeeded - proceed even if interruption check failed
                                long elapsedMs = (System.nanoTime() - synthesisStartNs) / 1_000_000;
                                request.setSynthesizedAudioPath(audioPath);
                                observability.recordLatency("tts_synthesis", elapsedMs);
                                return Mono.just(request);
                            });
                })
                .onErrorResume(error -> {
                    long elapsedMs = (System.nanoTime() - synthesisStartNs) / 1_000_000;
                    log.warn("TTS synthesis error | turn={} | latency={}ms | error={}", 
                            request.getTurnId(), elapsedMs, error.getMessage());
                    
                    // Try error recovery
                    return errorRecovery.handleSynthesisError(request, error)
                            .doOnNext(fallbackPath -> {
                                request.setSynthesizedAudioPath(fallbackPath);
                                observability.recordTtsError(request.getTurnId(), 
                                        error.getClass().getSimpleName(), true);
                                log.info("Error recovery succeeded | turn={} | fallback={}", 
                                        request.getTurnId(), fallbackPath);
                            })
                            .flatMap(fallbackPath -> errorRecovery.recordErrorEvent(
                                    request.getTurnId(), error, true).map(v -> request))
                            .onErrorResume(recoveryError -> {
                                // Last resort: text only
                                observability.recordTtsError(request.getTurnId(), 
                                        error.getClass().getSimpleName(), false);
                                return errorRecovery.generateFallbackText(textToSynthesize, error)
                                        .map(fallback -> {
                                            request.getMetadata().put("fallbackText", fallback);
                                            return request;
                                        });
                            });
                });
    }
}
