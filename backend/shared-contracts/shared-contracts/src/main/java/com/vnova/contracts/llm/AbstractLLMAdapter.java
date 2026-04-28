package com.vnova.contracts.llm;

import java.util.concurrent.CompletableFuture;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Base abstract class for {@link LLMAdapter} implementations.
 *
 * <p>
 * Provides a default implementation of {@link #generateAsync(LLMRequest)}
 * that wraps the synchronous {@link #generate(LLMRequest)} call into a
 * {@link CompletableFuture}. This ensures that even for LLM APIs that
 * do not expose a native non-blocking client, the application's main
 * thread is not blocked by the HTTP call.
 * </p>
 *
 * <p>
 * If an adapter's underlying client (e.g., Spring {@code WebClient} or
 * an async SDK) explicitly supports non-blocking operations, the adapter
 * should override {@code generateAsync} to avoid tying up threads in the
 * common ForkJoinPool.
 * </p>
 */
public abstract class AbstractLLMAdapter implements LLMAdapter {

    /**
     * Senders a prompt to the underlying LLM provider synchronously.
     * Concrete subclasses must implement this to perform the actual
     * HTTP call or native SDK invocation.
     *
     * @param request the vendor-agnostic request
     * @return the vendor-agnostic response
     * @throws LLMException if the provider call fails
     */
    @Override
    public abstract LLMResponse generate(LLMRequest request);

    /**
     * Executes the synchronous {@link #generate(LLMRequest)} method
     * on a separate thread using {@link CompletableFuture#supplyAsync}.
     *
     * <p>
     * Subclasses with access to native asynchronous clients should
     * override this method for true non-blocking I/O.
     * </p>
     *
     * @param request the vendor-agnostic request
     * @return a future that completes with the vendor-agnostic response
     */
    @Override
    public CompletableFuture<LLMResponse> generateAsync(LLMRequest request) {
        return CompletableFuture.supplyAsync(() -> generate(request));
    }

    @Override
    public Mono<LLMResponse> generateReactive(LLMRequest request) {
        return Mono.fromCallable(() -> generate(request))
                .subscribeOn(Schedulers.boundedElastic());
    }
}
