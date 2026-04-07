package com.vnova.core.application;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.vnova.contracts.action.ActionType;
import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.memory.MemorySnapshot;

import reactor.core.publisher.Mono;

@Service
public class DefaultAiClient implements AiClient {

    @Override
    public Mono<AiResponse> reason(ConversationRequest request, MemorySnapshot memory) {
        return Mono.just(new AiResponse(
                "AI client not configured.",
                ActionType.GENERAL,
                Map.of(),
                Map.of(),
                Map.of("reason", "DEFAULT_AI_CLIENT"),
                List.of(),
                0.0));
    }
}
