package com.vnova.core.turn.service.confirmation;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.vnova.core.turn.service.preferences.UserPreferencesService;

import reactor.core.publisher.Mono;

/**
 * Implementation of ActionConfirmationService.
 * Manages action classification, confirmation generation, and response tracking.
 */
@Service
public class ActionConfirmationServiceImpl implements ActionConfirmationService {

    private static final Logger log = LoggerFactory.getLogger(ActionConfirmationServiceImpl.class);

    private final UserPreferencesService userPreferencesService;
    
    // In-memory confirmation storage (TODO: Replace with database)
    private final ConcurrentHashMap<UUID, ConfirmationRequest> pendingConfirmations = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, CompletableFuture<ConfirmationResult>> confirmationFutures = new ConcurrentHashMap<>();

    public ActionConfirmationServiceImpl(UserPreferencesService userPreferencesService) {
        this.userPreferencesService = userPreferencesService;
    }

    @Override
    public Mono<CriticalityLevel> classifyAction(
            String actionType,
            String actionTarget,
            Map<String, Object> actionDetails
    ) {
        return Mono.fromCallable(() -> {
            // Classify based on action type
            String upperAction = actionType.toUpperCase();
            
            if (upperAction.contains("DELETE") || upperAction.contains("REMOVE_ALL") || 
                upperAction.contains("CLEAR") || upperAction.contains("PURGE")) {
                return CriticalityLevel.CRITICAL;
            }
            
            if (upperAction.contains("PAYMENT") || upperAction.contains("CHECKOUT") || 
                upperAction.contains("TRANSACTION") || upperAction.contains("REFUND") ||
                upperAction.contains("PASSWORD") || upperAction.contains("PERMISSION")) {
                return CriticalityLevel.IMPORTANT;
            }
            
            if (upperAction.contains("ADD") || upperAction.contains("UPDATE") || 
                upperAction.contains("MODIFY") || upperAction.contains("CHANGE")) {
                return CriticalityLevel.NORMAL;
            }
            
            // Default: Low criticality
            return CriticalityLevel.LOW;
        });
    }

    @Override
    public Mono<Boolean> requiresConfirmation(
            String actionType,
            UUID userId,
            Map<String, Object> actionDetails
    ) {
        return classifyAction(actionType, null, actionDetails)
                .flatMap(criticality -> {
                    // Forced confirmations always needed
                    if (criticality.isConfirmationForced()) {
                        return Mono.just(true);
                    }
                    
                    // For other criticalities, check user preferences
                    if (criticality.isConfirmationRequired()) {
                        return userPreferencesService.requiresConfirmations(userId);
                    }
                    
                    return Mono.just(false);
                });
    }

    @Override
    public Mono<String> generateConfirmationPrompt(
            String actionType,
            String actionTarget,
            Map<String, Object> actionDetails
    ) {
        return classifyAction(actionType, actionTarget, actionDetails)
                .map(criticality -> generatePromptForAction(actionType, actionTarget, criticality, actionDetails));
    }

    @Override
    public Mono<ConfirmationRequest> createConfirmationRequest(
            UUID userId,
            String actionType,
            String actionTarget,
            String confirmationPrompt
    ) {
        return classifyAction(actionType, actionTarget, null)
                .map(criticality -> {
                    UUID confirmationId = UUID.randomUUID();
                    ConfirmationRequest request = new ConfirmationRequest(
                            confirmationId,
                            userId,
                            actionType + ":" + actionTarget,
                            criticality,
                            confirmationPrompt,
                            criticality.getConfirmationTimeoutMs()
                    );
                    
                    pendingConfirmations.put(confirmationId, request);
                    confirmationFutures.put(confirmationId, new CompletableFuture<>());
                    
                    log.info("Confirmation request created | confirmationId={} | userId={} | action={} | criticality={}",
                            confirmationId, userId, actionType, criticality);
                    
                    return request;
                });
    }

    @Override
    public Mono<ConfirmationResult> awaitConfirmation(UUID confirmationId, Duration timeout) {
        return Mono.fromFuture(() -> {
            CompletableFuture<ConfirmationResult> future = confirmationFutures.get(confirmationId);
            if (future == null) {
                return CompletableFuture.failedFuture(
                        new IllegalArgumentException("Confirmation not found: " + confirmationId)
                );
            }
            
            // Apply timeout
            if (timeout != null && timeout.toMillis() > 0) {
                return future.orTimeout(timeout.toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
            }
            
            return future;
        });
    }

    @Override
    public Mono<ConfirmationResult> recordConfirmationResponse(
            UUID confirmationId,
            boolean approved,
            String userResponse
    ) {
        return Mono.fromCallable(() -> {
            ConfirmationRequest request = pendingConfirmations.get(confirmationId);
            if (request == null) {
                throw new IllegalArgumentException("Confirmation not found: " + confirmationId);
            }
            
            long now = System.currentTimeMillis();
            long durationMs = now - request.getCreatedAtMs();
            
            ConfirmationResult result = ConfirmationResult.builder()
                    .confirmationId(confirmationId)
                    .approved(approved)
                    .completedAtMs(now)
                    .durationMs(durationMs)
                    .userResponse(userResponse)
                    .build();
            
            // Resolve the future
            CompletableFuture<ConfirmationResult> future = confirmationFutures.get(confirmationId);
            if (future != null) {
                future.complete(result);
            }
            
            // Clean up
            pendingConfirmations.remove(confirmationId);
            confirmationFutures.remove(confirmationId);
            
            log.info("Confirmation response recorded | confirmationId={} | approved={} | durationMs={}",
                    confirmationId, approved, durationMs);
            
            return result;
        });
    }

    @Override
    public Mono<Void> cancelConfirmation(UUID confirmationId) {
        return Mono.fromRunnable(() -> {
            CompletableFuture<ConfirmationResult> future = confirmationFutures.get(confirmationId);
            if (future != null && !future.isDone()) {
                future.cancel(false);
            }
            
            pendingConfirmations.remove(confirmationId);
            confirmationFutures.remove(confirmationId);
            
            log.info("Confirmation cancelled | confirmationId={}", confirmationId);
        });
    }

    /**
     * Generate a human-friendly confirmation prompt for the action.
     */
    private String generatePromptForAction(
            String actionType,
            String actionTarget,
            CriticalityLevel criticality,
            Map<String, Object> actionDetails
    ) {
        String upperAction = actionType.toUpperCase();
        
        if (upperAction.contains("DELETE")) {
            if (upperAction.contains("ACCOUNT")) {
                return "Are you sure you want to permanently delete your account? This action cannot be undone. Say YES or NO.";
            }
            if (upperAction.contains("ORDER")) {
                return String.format("Are you sure you want to delete order %s? Say YES or NO.", actionTarget);
            }
            return "Are you sure you want to delete this? Say YES or NO.";
        }
        
        if (upperAction.contains("PAYMENT")) {
            Object amount = actionDetails != null ? actionDetails.get("amount") : null;
            if (amount != null) {
                return String.format("Proceed with payment of %s? Say YES or NO.", amount);
            }
            return "Proceed with payment? Say YES or NO.";
        }
        
        if (upperAction.contains("CHECKOUT")) {
            return "Proceed to checkout? Say YES or NO.";
        }
        
        if (upperAction.contains("PASSWORD")) {
            return "Confirm password change? Say YES or NO.";
        }
        
        return "Confirm this action? Say YES or NO.";
    }
}
