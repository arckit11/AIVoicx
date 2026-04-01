package com.vnova.core.llm.adapters;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.springframework.stereotype.Component;

import com.vnova.contracts.llm.LLMAdapter;
import com.vnova.contracts.llm.LLMProvider;
import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;

/**
 * Development fallback adapter to allow the application to start without a real
 * provider integration.
 */
@Component
public class NoOpGeminiAdapter implements LLMAdapter {

    @Override
    public LLMProvider getProvider() {
        return LLMProvider.GEMINI;
    }

    @Override
    public LLMResponse generate(LLMRequest request) {
        LLMResponse response = new LLMResponse();
        response.setContent("LLM adapter not configured (NoOpGeminiAdapter).");
        response.setModel("noop");
        response.setMetadata(Map.of(
                "adapter", getClass().getSimpleName(),
                "provider", getProvider().name()));
        return response;
    }

    @Override
    public CompletableFuture<LLMResponse> generateAsync(LLMRequest request) {
        return CompletableFuture.completedFuture(generate(request));
    }
}
