package com.vnova.core.authorization;

import java.util.Collections;
import java.util.List;

/**
 * Immutable per-request identity context extracted from the JWT token.
 *
 * <p>This context is built by the {@link JwtAuthenticationFilter} and attached
 * to Reactor's context so downstream services (conversation, AI orchestrator,
 * action authorization, commerce execution) can access identity info without
 * re-parsing the token.</p>
 *
 * @param userId        authenticated user's identifier
 * @param tenantId      tenant the user belongs to
 * @param roles         granted roles (USER, ADMIN, etc.)
 * @param sessionId     session identifier (from X-Session-ID header or generated)
 * @param correlationId correlation identifier for distributed tracing
 */
public record RequestContext(
        String userId,
        String tenantId,
        List<String> roles,
        String sessionId,
        String correlationId
) {
    /**
     * Compact constructor — defensively copies the roles list.
     */
    public RequestContext {
        roles = roles == null ? List.of() : Collections.unmodifiableList(roles);
    }

    /**
     * Checks whether the user has the specified role.
     */
    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }

    public RequestContext withCorrelationId(String correlationId) {
        return new RequestContext(userId, tenantId, roles, sessionId, correlationId);
    }

    public RequestContext withTenantId(String tenantId) {
        return new RequestContext(userId, tenantId, roles, sessionId, correlationId);
    }

    public RequestContext withSessionId(String sessionId) {
        return new RequestContext(userId, tenantId, roles, sessionId, correlationId);
    }

    public RequestContext withUserId(String userId) {
        return new RequestContext(userId, tenantId, roles, sessionId, correlationId);
    }
}
