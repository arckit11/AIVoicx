package com.vnova.llm.prompt;

import java.util.Collections;
import java.util.List;

/**
 * Encapsulates the runtime context needed to populate system-level prompt
 * variables.
 */
public class PromptContext {

    private final String sessionId;
    private final String tenantId;
    private final String conversationHistory;
    private final List<String> availableActions;

    public PromptContext(String sessionId, String tenantId, String conversationHistory, List<String> availableActions) {
        this.sessionId = sessionId;
        this.tenantId = tenantId;
        this.conversationHistory = conversationHistory != null ? conversationHistory : "";
        this.availableActions = availableActions != null ? List.copyOf(availableActions) : Collections.emptyList();
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getConversationHistory() {
        return conversationHistory;
    }

    public List<String> getAvailableActions() {
        return availableActions;
    }
}
