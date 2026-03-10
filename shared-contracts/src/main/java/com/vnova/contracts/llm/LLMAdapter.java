package com.vnova.contracts.llm;

/**
 * Adapter interface that isolates provider-specific LLM logic.
 *
 * <p>
 * Each LLM provider (Gemini, OpenAI, local models, etc.) implements
 * this interface with its own HTTP client, authentication, and
 * request/response mapping. The rest of the platform interacts only
 * with this contract, never with provider SDKs directly.
 * </p>
 *
 * <h3>Implementation pattern</h3>
 * 
 * <pre>
 * {@code
 * &#64;Service
 * public class GeminiAdapter implements LLMAdapter {
 *
 *     private final GeminiClient client;
 *
 *     public GeminiAdapter(GeminiClient client) {
 *         this.client = client;
 *     }
 *
 *     &#64;Override
 *     public LLMProvider getProvider() {
 *         return LLMProvider.GEMINI;
 *     }
 *
 *     &#64;Override
 *     public LLMResponse generate(LLMRequest request) {
 *         // 1. Map LLMRequest → Gemini-native request
 *         // 2. Call Gemini API via client
 *         // 3. Map Gemini-native response → LLMResponse
 *         long start = System.currentTimeMillis();
 *         var geminiResult = client.generate(request.getPrompt(), ...);
 *         long latency = System.currentTimeMillis() - start;
 *
 *         LLMResponse response = new LLMResponse();
 *         response.setContent(geminiResult.getText());
 *         response.setModel(geminiResult.getModelId());
 *         response.setProviderName("Gemini");
 *         response.setLatencyMs(latency);
 *         response.setTokenUsage(LLMResponse.TokenUsage.of(
 *                 geminiResult.getInputTokens(),
 *                 geminiResult.getOutputTokens()));
 *         return response;
 *     }
 * }
 * }
 * </pre>
 *
 * @see LLMProvider
 * @see LLMService
 */
public interface LLMAdapter {

    /**
     * Returns the provider this adapter handles.
     *
     * <p>
     * Used by adapter factories to look up the correct implementation
     * for a given {@link LLMProvider}.
     * </p>
     *
     * @return the provider enum constant
     */
    LLMProvider getProvider();

    /**
     * Sends a prompt to the underlying LLM provider and returns
     * a standardized response.
     *
     * @param request the vendor-agnostic request
     * @return the vendor-agnostic response
     * @throws LLMException if the provider call fails
     */
    LLMResponse generate(LLMRequest request);
}
