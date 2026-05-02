package com.vnova.core.rag.service;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.vnova.core.rag.dto.RAGContext;
import com.vnova.core.rag.dto.RAGResult;
import com.vnova.core.rag.repository.RAGRepository;

import reactor.core.publisher.Mono;

/**
 * Retrieval-Augmented Generation (RAG) Service
 * 
 * Retrieves relevant context from the database based on user queries
 * and feeds it into the LLM for better, data-informed responses.
 * 
 * Supports:
 * - Product catalog retrieval
 * - Conversation history
 * - User memory/preferences
 * - Session context
 */
@Service
public class RAGService {

    private static final Logger log = LoggerFactory.getLogger(RAGService.class);

    private final RAGRepository ragRepository;

    public RAGService(RAGRepository ragRepository) {
        this.ragRepository = ragRepository;
    }

    /**
     * Retrieve context for a user query
     * 
     * @param tenantId Tenant identifier
     * @param sessionId Session identifier
     * @param userId User identifier
     * @param query User's query/prompt
     * @return RAGResult with relevant context
     */
    public Mono<RAGResult> retrieveContext(UUID tenantId, UUID sessionId, String userId, String query) {
        log.debug("[RAG] Retrieving context for query: {} | tenant={} session={}", 
            query, tenantId, sessionId);

        return Mono.zip(
                // Retrieve similar products from catalog
                ragRepository.findRelevantProducts(tenantId, query),
                
                // Retrieve conversation history for context
                ragRepository.findSessionHistory(tenantId, sessionId),
                
                // Retrieve user preferences/memory
                ragRepository.findUserMemory(tenantId, userId)
        )
        .map(tuple -> {
            List<String> products = tuple.getT1();
            List<String> conversationHistory = tuple.getT2();
            List<String> userPreferences = tuple.getT3();

            RAGResult result = new RAGResult(
                tenantId,
                sessionId,
                query,
                products,
                conversationHistory,
                userPreferences
            );

            log.debug("[RAG] Context retrieved | products={} history={} preferences={}",
                products.size(), conversationHistory.size(), userPreferences.size());

            return result;
        })
        .onErrorResume(ex -> {
            log.error("[RAG] Error retrieving context", ex);
            // Return empty context on error, don't fail the entire flow
            return Mono.just(new RAGResult(tenantId, sessionId, query, 
                List.of(), List.of(), List.of()));
        });
    }

    /**
     * Build augmented prompt with RAG context
     * 
     * @param originalPrompt Original user prompt
     * @param ragContext Retrieved context
     * @return Augmented prompt with context injected
     */
    public String buildAugmentedPrompt(String originalPrompt, RAGContext ragContext) {
        StringBuilder augmentedPrompt = new StringBuilder();

        // System context
        augmentedPrompt.append("## SYSTEM CONTEXT\n\n");

        // Add product context if available
        if (!ragContext.getRelevantProducts().isEmpty()) {
            augmentedPrompt.append("### Available Products\n");
            ragContext.getRelevantProducts().stream()
                .limit(5) // Limit to 5 products to avoid token explosion
                .forEach(product -> augmentedPrompt.append("- ").append(product).append("\n"));
            augmentedPrompt.append("\n");
        }

        // Add conversation history if available
        if (!ragContext.getConversationHistory().isEmpty()) {
            augmentedPrompt.append("### Recent Conversation\n");
            ragContext.getConversationHistory().stream()
                .limit(3) // Limit to last 3 exchanges
                .forEach(turn -> augmentedPrompt.append(turn).append("\n"));
            augmentedPrompt.append("\n");
        }

        // Add user preferences if available
        if (!ragContext.getUserPreferences().isEmpty()) {
            augmentedPrompt.append("### User Preferences & Memory\n");
            ragContext.getUserPreferences().stream()
                .forEach(pref -> augmentedPrompt.append("- ").append(pref).append("\n"));
            augmentedPrompt.append("\n");
        }

        // Original user query
        augmentedPrompt.append("## USER QUERY\n\n");
        augmentedPrompt.append(originalPrompt);

        return augmentedPrompt.toString();
    }

    /**
     * Async version with reactive stream
     */
    public Mono<String> retrieveAndAugmentPrompt(
            UUID tenantId,
            UUID sessionId,
            String userId,
            String originalPrompt) {
        
        return retrieveContext(tenantId, sessionId, userId, originalPrompt)
            .map(ragResult -> {
                RAGContext context = RAGContext.from(ragResult);
                return buildAugmentedPrompt(originalPrompt, context);
            });
    }
}
