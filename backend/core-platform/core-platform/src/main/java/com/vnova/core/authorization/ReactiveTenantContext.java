package com.vnova.core.authorization;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import reactor.core.publisher.Mono;

/**
 * Utility to retrieve tenant and request information from the Reactive context.
 * 
 * Supports both SecurityContext-based retrieval and direct RequestContext retrieval
 * from the Reactor Context.
 */
public final class ReactiveTenantContext {

    private ReactiveTenantContext() {
        // Utility class
    }

    /**
     * Extracts the entire RequestContext from the Reactor context.
     * This is the preferred method for internal platform components.
     */
    public static Mono<RequestContext> getRequestContext() {
        return Mono.deferContextual(ctx -> {
            if (ctx.hasKey(RequestContext.class)) {
                return Mono.just(ctx.get(RequestContext.class));
            }
            return Mono.empty();
        });
    }

    /**
     * Extracts the tenantId from the RequestContext or the authenticated principal.
     */
    public static Mono<String> getTenantId() {
        return getRequestContext()
                .map(RequestContext::tenantId)
                .switchIfEmpty(
                    ReactiveSecurityContextHolder.getContext()
                        .map(SecurityContext::getAuthentication)
                        .filter(Authentication::isAuthenticated)
                        .map(auth -> (String) auth.getPrincipal()) // Assumes login/principals are tenant-aware or use userId
                )
                .switchIfEmpty(Mono.error(new RuntimeException("Tenant authentication missing from context")));
    }

    /**
     * Extracts the sessionId from the RequestContext.
     */
    public static Mono<String> getSessionId() {
        return getRequestContext()
                .map(RequestContext::sessionId)
                .switchIfEmpty(Mono.error(new RuntimeException("Session information missing from context")));
    }

    /**
     * Extracts the correlationId from the RequestContext.
     */
    public static Mono<String> getCorrelationId() {
        return getRequestContext()
                .map(RequestContext::correlationId)
                .defaultIfEmpty("none");
    }
}
