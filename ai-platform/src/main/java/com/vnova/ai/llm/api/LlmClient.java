package com.vnova.ai.llm.api;

public interface LlmClient {
    LlmResponse generate(LlmRequest request);

    String provider();
}

