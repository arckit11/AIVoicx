package com.vnova.contracts.llm;

import java.util.concurrent.CompletableFuture;
import reactor.core.publisher.Mono;

/**
 * Vendor-agnostic interface for Large Language Model interactions.
 *
 * <p>
 * Provides both <b>synchronous</b> and <b>asynchronous</b> generation
 * methods. Implementations wrap a specific LLM provider (e.g., Gemini,
 * OpenAI, local models) and translate between the provider's API and
 * the shared {@link LLMRequest}/{@link LLMResponse} contracts.
 * </p>
 *
 * <p>
 * This keeps the platform decoupled from any single LLM vendor,
 * allowing providers to be swapped or composed without changing
 * business logic.
 * </p>
 *
 * <h3>Usage</h3>
 * 
 * <pre>{@code
 * // Synchronous
 * LLMResponse response = llmService.generate(request);
 *
 * // Asynchronous
 * llmService.generateAsync(request)
 *         .thenAccept(response -> process(response))
 *         .exceptionally(ex -> handleError(ex));
 * }</pre>
 *
 * <p>
 * Pure Java — no Spring annotations. Implementations may use
 * Spring {@code @Service} or {@code @Component} as needed.
 * </p>
 */
public interface LLMService {

    /**
     * Generates a response from the language model synchronously.
     *
     * <p>
     * Blocks the calling thread until the provider returns a response.
     * Prefer {@link #generateAsync(LLMRequest)} for non-blocking I/O
     * or when calling from reactive pipelines.
     * </p>
     *
     * @param request the prompt, configuration, and parameters for the LLM call
     * @return the model's generated response with content, token usage,
     *         provider name, and latency
     * @throws LLMException if the call to the underlying provider fails
     */
    LLMResponse generate(LLMRequest request);

    /**
     * Generates a response from the language model asynchronously.
     *
     * <p>
     * Returns immediately with a {@link CompletableFuture} that completes
     * when the provider responds. The future completes exceptionally with
     * {@link LLMException} on provider failures.
     * </p>
     *
     * <p>
     * The default implementation delegates to {@link #generate(LLMRequest)}
     * on the {@link CompletableFuture}'s default async executor. Implementations
     * may override this to use provider-native async APIs for better efficiency.
     * </p>
     *
     * @param request the prompt, configuration, and parameters for the LLM call
     * @return a future that completes with the model's response
     */
    default CompletableFuture<LLMResponse> generateAsync(LLMRequest request) {
        return CompletableFuture.supplyAsync(() -> generate(request));
    }

    /**
     * Generates a response through a reactive contract.
     *
     * <p>
     * Implementations may override this for native Reactor-based execution.
     * The default bridge delegates to {@link #generateAsync(LLMRequest)}.
     * </p>
     *
     * @param request the prompt, configuration, and parameters for the LLM call
     * @return a mono that emits the model response
     */
    default Mono<LLMResponse> generateReactive(LLMRequest request) {
        return Mono.fromFuture(() -> generateAsync(request));
    }
}
