package com.vnova.contracts.llm;

import java.util.concurrent.CompletableFuture;
import reactor.core.publisher.Mono;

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
 * &#64;Component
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
 *         var geminiResult = client.generate(request.getPrompt());
 *         return mapResponse(geminiResult);
 *     }
 *
 *     &#64;Override
 *     public CompletableFuture<LLMResponse> generateAsync(LLMRequest request) {
 *         return client.generateAsync(request.getPrompt())
 *                 .thenApply(this::mapResponse);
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
     * Sends a prompt to the underlying LLM provider synchronously.
     *
     * @param request the vendor-agnostic request
     * @return the vendor-agnostic response
     * @throws LLMException if the provider call fails
     */
    LLMResponse generate(LLMRequest request);

    /**
     * Sends a prompt to the underlying LLM provider asynchronously.
     *
     * <p>
     * Adapters should prefer using native asynchronous HTTP clients
     * (like Spring's WebClient or the provider's native async SDK)
     * rather than blocking threads in a thread pool.
     * </p>
     *
     * @param request the vendor-agnostic request
     * @return a future that completes with the vendor-agnostic response
     */
    CompletableFuture<LLMResponse> generateAsync(LLMRequest request);

    /**
     * Sends a prompt to the underlying LLM provider using a reactive contract.
     *
     * <p>
     * Implementations with native reactive I/O should override this method.
     * The default bridge reuses {@link #generateAsync(LLMRequest)} so existing
     * adapters remain source-compatible.
     * </p>
     *
     * @param request the vendor-agnostic request
     * @return a mono that emits the vendor-agnostic response
     */
    default Mono<LLMResponse> generateReactive(LLMRequest request) {
        return Mono.fromFuture(() -> generateAsync(request));
    }
}
