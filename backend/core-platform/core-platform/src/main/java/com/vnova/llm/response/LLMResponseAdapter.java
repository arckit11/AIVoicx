package com.vnova.llm.response;

/**
 * Interface for adapters that convert vendor-specific LLM responses into
 * the vendor-independent NormalizedLLMResponse used by the platform.
 *
 * <p>
 * Different implementations of this interface will exist for different vendors
 * (e.g., GeminiResponseAdapter, OpenAIResponseAdapter).
 * </p>
 */
public interface LLMResponseAdapter {

    /**
     * Converts a raw vendor-specific response string into a normalized response.
     *
     * @param rawResponse the raw response string from the LLM provider
     * @return the standardized NormalizedLLMResponse
     */
    NormalizedLLMResponse adapt(String rawResponse);
}
