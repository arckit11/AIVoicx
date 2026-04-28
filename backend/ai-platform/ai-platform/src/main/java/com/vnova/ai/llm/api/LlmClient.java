package com.vnova.ai.llm.api;

import reactor.core.publisher.Mono;

public interface LlmClient {
    default LlmResponse generate(LlmRequest request) {
        return generateReactive(request).toFuture().join();
    }

    Mono<LlmResponse> generateReactive(LlmRequest request);

    String provider();

    default boolean validate(LlmRequest request) {
        return true;
    }

    default String modelInfo() {
        return "Unknown LLM Model";
    }
}
