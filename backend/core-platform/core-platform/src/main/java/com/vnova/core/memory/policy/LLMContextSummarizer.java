package com.vnova.core.memory.policy;

import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.application.AiClient;
import com.vnova.core.authorization.ReactiveTenantContext;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.repository.ConversationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class LLMContextSummarizer implements ContextPruner {

    private static final Logger log = LoggerFactory.getLogger(LLMContextSummarizer.class);
    private static final String SYSTEM_ROLE = "system";

    private final AiClient aiClient;
    private final ConversationRepository conversationRepository;
    private final TokenEstimator tokenEstimator;

    public LLMContextSummarizer(AiClient aiClient,
            ConversationRepository conversationRepository,
            TokenEstimator tokenEstimator) {
        this.aiClient = aiClient;
        this.conversationRepository = conversationRepository;
        this.tokenEstimator = tokenEstimator;
    }

    @Override
    public Mono<Void> prune(String sessionId, MemorySnapshot currentSnapshot, int excessTokens) {
        return ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> conversationRepository
                        .findByTenantIdAndSessionIdOrderByCreatedAtAsc(
                                UUID.fromString(tenantId), UUID.fromString(sessionId))
                        .collectList()
                        .flatMap(turns -> summarizeAndPrune(tenantId, sessionId, turns, excessTokens)));
    }

    private Mono<Void> summarizeAndPrune(String tenantId, String sessionId, List<ConversationTurnEntity> turns,
            int excessTokens) {
        if (turns.isEmpty()) {
            return Mono.empty();
        }

        int tokensToPrune = 0;
        int endIndex = 0;

        // Find the boundary of messages to summarize to cover the excess tokens
        for (int i = 0; i < turns.size(); i++) {
            ConversationTurnEntity turn = turns.get(i);
            tokensToPrune += tokenEstimator.estimate(turn.getContent());
            endIndex = i;
            if (tokensToPrune >= excessTokens) {
                break;
            }
        }

        // Idempotency / Avoid useless summarization:
        // If the only message chosen to be summarized is ALREADY a system summary,
        // and we haven't grabbed any new context, append at least one more message
        // so that the summarization actually merges new context into the old summary.
        if (endIndex == 0 && isSystemSummary(turns.get(0))) {
            if (turns.size() > 1) {
                endIndex = 1;
            } else {
                // Nothing else to summarize, give up
                log.debug("Idempotency triggered: Only a system summary exists and no other turns can be pruned.");
                return Mono.empty();
            }
        }

        // Sublist is exclusive on the right, so we add 1
        List<ConversationTurnEntity> turnsToSummarize = turns.subList(0, endIndex + 1);
        List<UUID> idsToDelete = turnsToSummarize.stream()
                .map(ConversationTurnEntity::getId)
                .toList();

        // Convert the turns to be summarized into a compact format to give to the LLM
        StringBuilder contentBuilder = new StringBuilder();
        for (ConversationTurnEntity t : turnsToSummarize) {
            contentBuilder.append(t.getRole().toUpperCase()).append(": ").append(t.getContent()).append("\n");
        }
        String contentToSummarize = contentBuilder.toString();

        log.info("Triggering background summarization for session {} over {} turns.", sessionId,
                turnsToSummarize.size());

        ConversationRequest summaryRequest = new ConversationRequest(
                sessionId,
                "Please generate a concise, objective summary of the provided conversation history. Respond ONLY with the summary.",
                Map.of("isSystemSummarization", true));

        MemorySnapshot partialMemory = MemorySnapshot.of(
                sessionId,
                List.of(new MemorySnapshot.TurnSummary("system", "summary", contentToSummarize, Instant.now())),
                Map.of(),
                Instant.now());

        // The timestamp of the *new* turn should match the newest timestamp
        // of the block we are summarizing, keeping chronological order intact relative
        // to non-summarized turns.
        Instant summaryBatchTimestamp = turnsToSummarize.get(turnsToSummarize.size() - 1).getCreatedAt();

        return aiClient.reason(summaryRequest, partialMemory)
                .flatMap(aiResponse -> createAndSaveSummaryTurn(tenantId, sessionId,
                        aiResponse.message(), summaryBatchTimestamp))
                .then(conversationRepository.deleteAllById(idsToDelete))
                .doOnSuccess(v -> log.info("Successfully summarized and pruned {} turns for session {}.",
                        turnsToSummarize.size(), sessionId))
                .doOnError(e -> log.error("Failed to summarize context for session {}", sessionId, e));
    }

    private Mono<ConversationTurnEntity> createAndSaveSummaryTurn(String tenantId, String sessionId,
            String summaryContent, Instant timestamp) {
        ConversationTurnEntity summarySummary = new ConversationTurnEntity();
        summarySummary.setTenantId(UUID.fromString(tenantId));
        summarySummary.setSessionId(UUID.fromString(sessionId));
        summarySummary.setRole(SYSTEM_ROLE);
        summarySummary.setTurnType("summary");
        summarySummary.setContent(summaryContent);
        summarySummary.setCreatedAt(timestamp);
        return conversationRepository.save(summarySummary);
    }

    private boolean isSystemSummary(ConversationTurnEntity turn) {
        return "summary".equals(turn.getTurnType());
    }
}
