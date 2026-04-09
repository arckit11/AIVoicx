package com.vnova.core.authorization;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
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
    private static final String REQUEST_ATTRIBUTE = "vnova.request.context";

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
                        : fallbackFromServletRequest()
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

    private static Mono<RequestContext> fallbackFromServletRequest() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getDetails() instanceof RequestContext requestContext) {
            return Mono.just(requestContext);
        }

        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            return Mono.empty();
        }

        HttpServletRequest request = servletAttributes.getRequest();
        Object value = request.getAttribute(REQUEST_ATTRIBUTE);
        if (value instanceof RequestContext requestContext) {
            return Mono.just(requestContext);
        }
        return Mono.empty();
    }
}
