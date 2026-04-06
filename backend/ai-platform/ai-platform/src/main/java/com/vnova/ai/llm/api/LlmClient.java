package com.vnova.ai.llm.api;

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
