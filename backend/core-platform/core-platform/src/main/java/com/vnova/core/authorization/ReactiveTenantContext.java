package com.vnova.core.authorization;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import reactor.core.publisher.Mono;

/**
 * Utility to retrieve tenant information from the Reactive security context.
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
        return ReactiveRequestContext.get();
    }

    /**
     * Extracts the tenantId from the RequestContext or the authenticated principal.
     */
    public static Mono<String> getTenantId() {
        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(Authentication::isAuthenticated)
                .map(ReactiveTenantContext::resolveTenantId)
                .switchIfEmpty(fallbackTenantId())
                .filter(tenantId -> tenantId != null && !tenantId.isBlank())
                .switchIfEmpty(Mono.error(new RuntimeException("Tenant authentication missing from context")));
    }

    private static Mono<String> fallbackTenantId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Mono.empty();
        }
        return Mono.justOrEmpty(resolveTenantId(authentication));
    }

    private static String resolveTenantId(Authentication authentication) {
        if (authentication.getDetails() instanceof RequestContext requestContext) {
            return requestContext.tenantId();
        }
        Object principal = authentication.getPrincipal();
        return principal != null ? principal.toString() : null;
    }
}
