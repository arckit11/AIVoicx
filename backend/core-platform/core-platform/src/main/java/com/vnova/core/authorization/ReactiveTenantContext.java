package com.vnova.core.authorization;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;

import reactor.core.publisher.Mono;

public final class ReactiveTenantContext {

    private ReactiveTenantContext() {
    }

    public static Mono<RequestContext> getRequestContext() {
        return Mono.deferContextual(ctx -> {
            if (ctx.hasKey(RequestContext.class)) {
                return Mono.just(ctx.get(RequestContext.class));
            }
            return Mono.empty();
        });
    }

    public static Mono<String> getTenantId() {
        return getRequestContext()
                .map(RequestContext::tenantId)
                .switchIfEmpty(ReactiveSecurityContextHolder.getContext()
                        .map(SecurityContext::getAuthentication)
                        .filter(Authentication::isAuthenticated)
                        .map(ReactiveTenantContext::resolveTenantId))
                .filter(tenantId -> tenantId != null && !tenantId.isBlank())
                .switchIfEmpty(Mono.error(new RuntimeException("Tenant authentication missing from context")));
    }

    public static Mono<String> getSessionId() {
        return getRequestContext()
                .map(RequestContext::sessionId)
                .switchIfEmpty(Mono.error(new RuntimeException("Session information missing from context")));
    }

    public static Mono<String> getCorrelationId() {
        return getRequestContext()
                .map(RequestContext::correlationId)
                .defaultIfEmpty("none");
    }

    private static String resolveTenantId(Authentication authentication) {
        if (authentication.getDetails() instanceof RequestContext requestContext) {
            return requestContext.tenantId();
        }
        Object principal = authentication.getPrincipal();
        return principal != null ? principal.toString() : null;
    }
}
