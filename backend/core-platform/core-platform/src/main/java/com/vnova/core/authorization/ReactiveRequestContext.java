package com.vnova.core.authorization;

import reactor.core.publisher.Mono;
import reactor.util.context.Context;

/**
 * Utility for reading and writing {@link RequestContext} via Reactor's Context API.
 *
 * <p>Usage pattern (same as {@code ReactiveTenantContext}):</p>
 * <pre>
 *   // Write (in filter):
 *   chain.filter(exchange).contextWrite(ReactiveRequestContext.set(ctx));
 *
 *   // Read (in downstream service):
 *   ReactiveRequestContext.get().flatMap(ctx -> ...);
 * </pre>
 */
public final class ReactiveRequestContext {

    private static final String CONTEXT_KEY = "vnova.request.context";

    private ReactiveRequestContext() {
        // utility class
    }

    /**
     * Reads the {@link RequestContext} from the reactive context.
     *
     * @return a Mono containing the RequestContext, or empty if not set
     */
    public static Mono<RequestContext> get() {
        return Mono.deferContextual(ctx ->
                ctx.hasKey(CONTEXT_KEY)
                        ? Mono.just(ctx.get(CONTEXT_KEY))
                        : Mono.empty()
        );
    }

    /**
     * Creates a Reactor Context containing the given {@link RequestContext}.
     * Use with {@code .contextWrite(ReactiveRequestContext.set(ctx))}.
     *
     * @param requestContext the request context to attach
     * @return a Reactor Context with the request context set
     */
    public static Context set(RequestContext requestContext) {
        return Context.of(CONTEXT_KEY, requestContext);
    }
}
