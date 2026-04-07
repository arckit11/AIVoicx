package com.vnova.core.context;

import org.springframework.stereotype.Component;

import reactor.core.publisher.Mono;
import reactor.util.context.Context;

/**
 * ✅ REACTIVE-SAFE TENANT CONTEXT
 * Replaces ThreadLocal with reactive Context for proper async/reactive flow.
 *
 * ThreadLocal is NOT reactive-safe and breaks in async scenarios.
 * This implementation uses Reactor's Context API for proper tenant/session isolation.
 */
@Component
public class ReactiveTenantContext {

    private static final String TENANT_ID_KEY = "tenantId";
    private static final String SESSION_ID_KEY = "sessionId";

    /**
     * Extract tenantId from reactive context.
     * Returns Mono<String> for use in reactive chains.
     */
    public static Mono<String> getTenantId() {
        return Mono.deferContextual(context ->
                Mono.justOrEmpty(context.get(TENANT_ID_KEY))
        );
    }

    /**
     * Extract sessionId from reactive context.
     */
    public static Mono<String> getSessionId() {
        return Mono.deferContextual(context ->
                Mono.justOrEmpty(context.get(SESSION_ID_KEY))
        );
    }

    /**
     * Create a context with tenant and session information.
     * Use with: .contextWrite(...)
     */
    public static Context createContext(String tenantId, String sessionId) {
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalArgumentException("tenantId must not be blank");
        }
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("sessionId must not be blank");
        }

        return Context.of(
                TENANT_ID_KEY, tenantId,
                SESSION_ID_KEY, sessionId
        );
    }

    /**
     * Validate that context is properly set in a reactive chain.
     * @throws IllegalStateException if tenantId or sessionId missing
     */
    public static Mono<Void> validateContextPresence() {
        return Mono.deferContextual(context -> {
            if (!context.hasKey(TENANT_ID_KEY) || !context.hasKey(SESSION_ID_KEY)) {
                return Mono.error(new IllegalStateException(
                        "Tenant context incomplete: missing tenantId or sessionId"));
            }
            return Mono.empty();
        });
    }
}
