package com.vnova.core.application;

import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.memory.MemorySnapshot;

import reactor.core.publisher.Mono;

/**
 * Abstraction for the AI reasoning layer.
 *
 * <p>
 * Accepts a conversation request together with the current memory snapshot
 * and returns the AI's response asynchronously. Implementations may call
 * an LLM service, apply prompt templates, or compose multiple reasoning
 * steps.
 * </p>
 */
@FunctionalInterface
public interface AiClient {

    /**
     * Sends a conversation request to the AI and returns its response.
     *
     * @param request the user's conversation input
     * @param memory  the current session memory snapshot for context
     * @return a Mono emitting the AI's response
     */
    Mono<AiResponse> reason(ConversationRequest request, MemorySnapshot memory);
}
