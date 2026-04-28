package com.vnova.ai.client;

import reactor.core.publisher.Mono;

/**
 * Provider-agnostic contract for invoking an LLM.
 *
 * <p>
 * Every provider adapter (OpenAI, Anthropic, etc.) <b>must</b> implement
 * this interface. The adapter is responsible for:
 * </p>
 * <ol>
 * <li>Converting an {@link LLMRequest} into the provider's wire format.</li>
 * <li>Executing the HTTP call.</li>
 * <li>Converting the provider response into an {@link LLMResponse}.</li>
 * <li>Translating <em>all</em> vendor-specific exceptions into
 * {@link com.vnova.ai.error.LLMException} — raw provider errors must
 * <b>never</b> leak past this boundary.</li>
 * </ol>
 *
 * <p>
 * Callers should wrap this through {@link SafeLLMClient} which adds an
 * extra defensive layer (catch-all mapping, logging, metrics).
 * </p>
 *
 * @since 1.0.0
 */
public interface LLMClient {

    /**
     * Accepts a fully constructed prompt, sends it to the LLM provider,
     * and returns a structured LLMResponse object.
     *
     * @param prompt the fully constructed prompt
     * @return a structured LLMResponse object
     */
    default LLMResponse sendPrompt(String prompt) {
        LLMRequest request = LLMRequest.builder()
                .model("default")
                .messages(java.util.List.of(new LLMRequest.Message("user", prompt != null ? prompt : "")))
                .build();
        return invoke(request).toFuture().join();
    }

    /**
     * Send a request to the LLM provider and return the response.
     *
     * @param request the provider-agnostic request payload
     * @return a {@link Mono} emitting the response, or signalling an
     *         {@link com.vnova.ai.error.LLMException} on failure
     */
    Mono<LLMResponse> invoke(LLMRequest request);

    /**
     * Human-readable identifier for this provider (e.g. {@code "openai"}).
     *
     * <p>
     * Default returns the simple class name; override for clarity.
     * </p>
     */
    default String providerName() {
        return getClass().getSimpleName();
    }
}
