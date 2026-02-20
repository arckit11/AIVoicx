package com.vnova.core.application;

import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.memory.MemorySnapshot;

/**
 * Client interface for communicating with the AI reasoning platform.
 */
public interface AiClient {

    /**
     * Send a conversation request (with memory context) to the AI layer
     * and receive a structured reasoning response.
     */
    AiResponse reason(ConversationRequest request, MemorySnapshot memory);
}
