package com.vnova.core.turn.service.clarification;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.service.preferences.UserPreferencesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Implementation of ClarificationGenerator.
 * Manages ambiguity detection, clarification prompt generation, and response tracking.
 */
@Service
public class ClarificationGeneratorImpl implements ClarificationGenerator {

    private static final Logger log = LoggerFactory.getLogger(ClarificationGeneratorImpl.class);

    private final UserPreferencesService userPreferencesService;
    
    // In-memory clarification storage (TODO: Replace with database)
    private final ConcurrentHashMap<UUID, ClarificationRequest> pendingClarifications = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, CompletableFuture<ClarificationResult>> clarificationFutures = new ConcurrentHashMap<>();

    public ClarificationGeneratorImpl(UserPreferencesService userPreferencesService) {
        this.userPreferencesService = userPreferencesService;
    }

    @Override
    public Mono<String> generateClarificationPrompt(
            String ambiguityDescription,
            String[] suggestedIntents
    ) {
        return Mono.fromCallable(() -> {
            if (suggestedIntents == null || suggestedIntents.length == 0) {
                return "I'm not sure what you meant. Could you rephrase that?";
            }
            
            if (suggestedIntents.length == 1) {
                return String.format("Did you mean %s?", suggestedIntents[0]);
            }
            
            StringBuilder prompt = new StringBuilder("Did you mean ");
            for (int i = 0; i < suggestedIntents.length; i++) {
                if (i > 0 && i == suggestedIntents.length - 1) {
                    prompt.append(" or ");
                } else if (i > 0) {
                    prompt.append(", ");
                }
                prompt.append(suggestedIntents[i]);
            }
            prompt.append("?");
            
            return prompt.toString();
        });
    }

    @Override
    public Mono<ClarificationRequest> createClarificationRequest(
            UUID userId,
            String ambiguityDescription,
            String clarificationPrompt,
            String[] suggestedOptions
    ) {
        return Mono.fromCallable(() -> {
            UUID clarificationId = UUID.randomUUID();
            ClarificationRequest request = new ClarificationRequest(
                    clarificationId,
                    userId,
                    ambiguityDescription,
                    clarificationPrompt,
                    suggestedOptions,
                    15000  // 15 second timeout for clarifications
            );
            
            pendingClarifications.put(clarificationId, request);
            clarificationFutures.put(clarificationId, new CompletableFuture<>());
            
            log.info("Clarification request created | clarificationId={} | userId={} | ambiguity={}",
                    clarificationId, userId, ambiguityDescription);
            
            return request;
        });
    }

    @Override
    public Mono<ClarificationResult> awaitClarification(UUID clarificationId, long timeoutMs) {
        return Mono.fromFuture(() -> {
            CompletableFuture<ClarificationResult> future = clarificationFutures.get(clarificationId);
            if (future == null) {
                return CompletableFuture.failedFuture(
                        new IllegalArgumentException("Clarification not found: " + clarificationId)
                );
            }
            
            if (timeoutMs > 0) {
                return future.orTimeout(timeoutMs, TimeUnit.MILLISECONDS);
            }
            
            return future;
        });
    }

    @Override
    public Mono<ClarificationResult> recordClarificationResponse(
            UUID clarificationId,
            String userSelection
    ) {
        return Mono.fromCallable(() -> {
            ClarificationRequest request = pendingClarifications.get(clarificationId);
            if (request == null) {
                throw new IllegalArgumentException("Clarification not found: " + clarificationId);
            }
            
            long now = System.currentTimeMillis();
            long durationMs = now - request.getCreatedAtMs();
            
            // Validate selection is one of the suggested options
            boolean isValid = userSelection != null;
            if (isValid && request.getSuggestedOptions() != null) {
                String lowerSelection = userSelection.toLowerCase();
                isValid = false;
                for (String option : request.getSuggestedOptions()) {
                    if (option.toLowerCase().contains(lowerSelection) || lowerSelection.contains(option.toLowerCase())) {
                        isValid = true;
                        break;
                    }
                }
            }
            
            ClarificationResult result = ClarificationResult.builder()
                    .clarificationId(clarificationId)
                    .userSelection(userSelection)
                    .completedAtMs(now)
                    .durationMs(durationMs)
                    .resolved(isValid)
                    .build();
            
            // Resolve the future
            CompletableFuture<ClarificationResult> future = clarificationFutures.get(clarificationId);
            if (future != null) {
                future.complete(result);
            }
            
            // Clean up
            pendingClarifications.remove(clarificationId);
            clarificationFutures.remove(clarificationId);
            
            log.info("Clarification response recorded | clarificationId={} | selection={} | resolved={} | durationMs={}",
                    clarificationId, userSelection, isValid, durationMs);
            
            return result;
        });
    }

    @Override
    public Mono<Void> cancelClarification(UUID clarificationId) {
        return Mono.fromRunnable(() -> {
            CompletableFuture<ClarificationResult> future = clarificationFutures.get(clarificationId);
            if (future != null && !future.isDone()) {
                future.cancel(false);
            }
            
            pendingClarifications.remove(clarificationId);
            clarificationFutures.remove(clarificationId);
            
            log.info("Clarification cancelled | clarificationId={}", clarificationId);
        });
    }

    @Override
    public Mono<Boolean> isAmbiguous(VoiceProcessingRequest request) {
        return Mono.fromCallable(() -> {
            // Check if request has ambiguity indicators
            Object ambiguous = request.getMetadata().get("isAmbiguous");
            if (ambiguous instanceof Boolean) {
                return (boolean) ambiguous;
            }
            
            Object confidence = request.getMetadata().get("confidence");
            if (confidence instanceof Number) {
                // Low confidence indicates ambiguity
                return ((Number) confidence).doubleValue() < 0.7;
            }
            
            return false;
        });
    }
}
