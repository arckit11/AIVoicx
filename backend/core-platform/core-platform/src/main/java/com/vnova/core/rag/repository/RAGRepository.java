package com.vnova.core.rag.repository;

import java.util.List;
import java.util.UUID;

import reactor.core.publisher.Mono;

/**
 * RAG Repository - Handles retrieval of context from data sources
 * 
 * Implementations will query:
 * - Product catalog for relevant items
 * - Conversation history for context
 * - User memory for preferences
 */
public interface RAGRepository {

    /**
     * Find products relevant to the query using semantic/keyword search
     */
    Mono<List<String>> findRelevantProducts(UUID tenantId, String query);

    /**
     * Retrieve recent conversation history for the session
     */
    Mono<List<String>> findSessionHistory(UUID tenantId, UUID sessionId);

    /**
     * Retrieve user preferences and memory
     */
    Mono<List<String>> findUserMemory(UUID tenantId, String userId);
}
