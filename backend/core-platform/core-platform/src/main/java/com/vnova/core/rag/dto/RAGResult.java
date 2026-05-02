package com.vnova.core.rag.dto;

import java.util.List;
import java.util.UUID;

/**
 * RAG Result DTO - returned from RAGService.retrieveContext()
 */
public class RAGResult {
    
    private final UUID tenantId;
    private final UUID sessionId;
    private final String query;
    private final List<String> relevantProducts;
    private final List<String> conversationHistory;
    private final List<String> userPreferences;

    public RAGResult(UUID tenantId, UUID sessionId, String query,
                    List<String> relevantProducts,
                    List<String> conversationHistory,
                    List<String> userPreferences) {
        this.tenantId = tenantId;
        this.sessionId = sessionId;
        this.query = query;
        this.relevantProducts = relevantProducts;
        this.conversationHistory = conversationHistory;
        this.userPreferences = userPreferences;
    }

    // Getters
    public UUID getTenantId() { return tenantId; }
    public UUID getSessionId() { return sessionId; }
    public String getQuery() { return query; }
    public List<String> getRelevantProducts() { return relevantProducts; }
    public List<String> getConversationHistory() { return conversationHistory; }
    public List<String> getUserPreferences() { return userPreferences; }

    @Override
    public String toString() {
        return "RAGResult{" +
                "tenantId=" + tenantId +
                ", sessionId=" + sessionId +
                ", query='" + query + '\'' +
                ", relevantProducts=" + relevantProducts.size() +
                ", conversationHistory=" + conversationHistory.size() +
                ", userPreferences=" + userPreferences.size() +
                '}';
    }
}
