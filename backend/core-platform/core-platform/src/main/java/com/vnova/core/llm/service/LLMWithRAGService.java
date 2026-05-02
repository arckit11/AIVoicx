package com.vnova.core.llm.service;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.contracts.llm.LLMService;
import com.vnova.core.rag.service.RAGService;

import reactor.core.publisher.Mono;

/**
 * LLM Service with RAG Integration
 * 
 * Orchestrates:
 * 1. RAG context retrieval (products, conversation history, user memory)
 * 2. Prompt augmentation with relevant context
 * 3. LLM generation via Gemini
 * 4. Response handling
 */
@Service
public class LLMWithRAGService {

    private static final Logger log = LoggerFactory.getLogger(LLMWithRAGService.class);

    private final RAGService ragService;
    private final LLMService llmService;

    public LLMWithRAGService(RAGService ragService, LLMService llmService) {
        this.ragService = ragService;
        this.llmService = llmService;
    }

    /**
     * Generate LLM response with RAG-augmented context
     * 
     * Flow:
     * 1. Retrieve context from RAG service (products, history, preferences)
     * 2. Augment the original prompt with retrieved context
     * 3. Send augmented prompt to LLM (Gemini)
     * 4. Return response
     * 
     * @param request Original LLM request
     * @param tenantId Tenant context
     * @param sessionId Session context
     * @param userId User context
     * @return LLMResponse with RAG-informed answer
     */
    public Mono<LLMResponse> generateWithRAG(
            LLMRequest request,
            UUID tenantId,
            UUID sessionId,
            String userId) {

        log.info("[LLM+RAG] Generating response with RAG context | tenant={} session={}", 
            tenantId, sessionId);

        // Step 1: Retrieve RAG context
        return ragService.retrieveAndAugmentPrompt(tenantId, sessionId, userId, request.getPrompt())
            // Step 2: Create new request with augmented prompt
            .flatMap(augmentedPrompt -> {
                LLMRequest augmentedRequest = createAugmentedRequest(request, augmentedPrompt);
                
                log.debug("[LLM+RAG] Augmented prompt length: {} chars", 
                    augmentedPrompt.length());
                
                // Step 3: Call LLM service
                return llmService.generateReactive(augmentedRequest);
            })
            // Step 4: Log and return
            .doOnNext(response -> {
                log.info("[LLM+RAG] Response generated | tokens={} latency={}ms",
                    response.getTokenUsage().getTotalTokens(),
                    response.getLatencyMs());
            })
            .doOnError(ex -> {
                log.error("[LLM+RAG] Error during generation", ex);
            });
    }

    /**
     * Create augmented request with RAG context
     */
    private LLMRequest createAugmentedRequest(LLMRequest original, String augmentedPrompt) {
        LLMRequest augmentedRequest = new LLMRequest(
                augmentedPrompt,
                original.getSystemMessage(),
                original.getSessionId(),
                original.getTenantId(),
                original.getMaxTokens(),
                original.getTemperature(),
                original.getParameters());
        augmentedRequest.setDeterministic(original.isDeterministic());
        augmentedRequest.setSeed(original.getSeed());
        return augmentedRequest;
    }

    /**
     * Synchronous wrapper for RAG-augmented generation
     */
    public LLMResponse generateWithRAGSync(
            LLMRequest request,
            UUID tenantId,
            UUID sessionId,
            String userId) {
        return generateWithRAG(request, tenantId, sessionId, userId)
            .block();
    }
}
