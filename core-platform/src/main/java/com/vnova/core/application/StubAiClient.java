package com.vnova.core.application;

import com.vnova.contracts.action.ActionType;
import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.memory.MemorySnapshot;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Stub AiClient — returns a placeholder response.
 * Replace with a real WebClient-based implementation when the AI platform is
 * ready.
 */
@Component
public class StubAiClient implements AiClient {

    @Override
    public AiResponse reason(ConversationRequest request, MemorySnapshot memory) {
        return new AiResponse(
                "AI platform not yet connected",
                ActionType.UNKNOWN,
                Map.of(),
                Map.of(),
                List.of(),
                0.0);
    }
}
