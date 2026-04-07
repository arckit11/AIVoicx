package com.vnova.core.memory.policy;

import com.vnova.contracts.memory.MemorySnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Service responsible for evaluating the context token size
 * against the configured policy and invoking the pruning sequence if necessary.
 * <p>
 * This bean is only registered when {@code memory.pruning.enabled=true}
 * (default).
 */
@Service
@ConditionalOnProperty(name = "memory.pruning.enabled", havingValue = "true", matchIfMissing = true)
public class ContextPruningTrigger {

    private static final Logger log = LoggerFactory.getLogger(ContextPruningTrigger.class);

    private final ContextSizePolicy policy;
    private final TokenEstimator tokenEstimator;
    private final ContextPruner contextPruner;
    private final ProtectedContextKeys protectedKeys;

    public ContextPruningTrigger(
            ContextSizePolicy policy,
            TokenEstimator tokenEstimator,
            ContextPruner contextPruner,
            ProtectedContextKeys protectedKeys) {
        this.policy = policy;
        this.tokenEstimator = tokenEstimator;
        this.contextPruner = contextPruner;
        this.protectedKeys = protectedKeys;
    }

    /**
     * Evaluates the active memory snapshot and triggers summarizing logic if the
     * token limit is breached.
     * 
     * @param snapshot the currently active memory snapshot payload
     * @return Mono returning the original snapshot (potentially untouched, or
     *         triggering a side effect pruning sequence)
     */
    public Mono<MemorySnapshot> evaluateAndPrune(MemorySnapshot snapshot) {
        if (snapshot == null || snapshot.recentTurns() == null || snapshot.recentTurns().isEmpty()) {
            return Mono.justOrEmpty(snapshot);
        }

        return Mono.fromCallable(() -> calculateTotalTokens(snapshot))
                .flatMap(currentTokens -> {
                    if (policy.needsPruning(currentTokens)) {
                        int tokensToPrune = policy.calculateTokensToPruneToSafeMargin(currentTokens);
                        log.info("Session [{}] threshold exceeded. Current: {}, SafeMargin: {}. Pruning {} tokens.",
                                snapshot.sessionId(), currentTokens, policy.getSafeMarginTokenThreshold(),
                                tokensToPrune);

                        // Execute pruning in the background / pipeline asynchronously
                        return contextPruner.prune(snapshot.sessionId(), snapshot, tokensToPrune)
                                .thenReturn(snapshot);
                    }

                    log.debug("Session [{}] within limits. Current: {}, SafeMargin: {}.",
                            snapshot.sessionId(), currentTokens, policy.getSafeMarginTokenThreshold());
                    return Mono.just(snapshot);
                });
    }

    int calculateTotalTokens(MemorySnapshot snapshot) {
        int total = 0;

        // Emulate tokens from conversation turns
        for (MemorySnapshot.TurnSummary turn : snapshot.recentTurns()) {
            if (turn.content() != null) {
                total += tokenEstimator.estimate(turn.content());
            }
        }

        // Only count tokens from PRUNABLE context metadata.
        // Protected keys (cart, checkout, payment, etc.) are excluded
        // because they cannot be removed and should not trigger pruning.
        if (snapshot.contextMetadata() != null && !snapshot.contextMetadata().isEmpty()) {
            Map<String, Object> prunableContext = protectedKeys.filterPrunable(snapshot.contextMetadata());
            if (!prunableContext.isEmpty()) {
                total += tokenEstimator.estimate(prunableContext.toString());
            }

            Map<String, Object> protectedContext = protectedKeys.filterProtected(snapshot.contextMetadata());
            if (!protectedContext.isEmpty()) {
                int protectedTokens = tokenEstimator.estimate(protectedContext.toString());
                log.debug("Session [{}] excluding {} protected tokens from pruning evaluation.",
                        snapshot.sessionId(), protectedTokens);
            }
        }

        return total;
    }
}
