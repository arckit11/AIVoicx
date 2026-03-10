package com.vnova.contracts.llm;

/**
 * Vendor-agnostic interface for Large Language Model interactions.
 *
 * <p>
 * Implementations of this interface wrap a specific LLM provider
 * (e.g., OpenAI, Anthropic, local models) and translate between
 * the provider's API and the shared {@link LLMRequest}/{@link LLMResponse}
 * contracts.
 * </p>
 *
 * <p>
 * This keeps the platform decoupled from any single LLM vendor,
 * allowing providers to be swapped or composed without changing
 * business logic.
 * </p>
 *
 * <p>
 * Pure Java — no Spring annotations. Implementations may use
 * Spring {@code @Service} or {@code @Component} as needed.
 * </p>
 */
public interface LLMService {

    /**
     * Generates a response from the language model for the given request.
     *
     * @param request the prompt, configuration, and parameters for the LLM call
     * @return the model's generated response with content and token usage
     * @throws LLMException if the call to the underlying provider fails
     */
    LLMResponse generate(LLMRequest request);
}
