package com.vnova.ai.llm.api;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;

public interface LlmClient {
    LlmResponse generate(LlmRequest request);

    String provider();

    default boolean validate(LlmRequest request) {
        return true;
    }

    default String modelInfo() {
        return "Unknown LLM Model";
    }
}

