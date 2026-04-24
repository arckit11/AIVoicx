package com.vnova.core.memory.record.security;

import com.vnova.core.events.PlatformEventDispatcher;
import com.vnova.core.events.TenantAccessViolationEvent;
import com.vnova.core.exception.CoreException;
import com.vnova.core.exception.ErrorCodes;
import com.vnova.core.memory.record.config.MemoryRecordProperties;
import com.vnova.core.memory.record.exception.MemoryRecordAccessDeniedException;
import com.vnova.core.memory.record.model.MemoryNamespace;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.Set;

/**
 * Role and namespace permission checks for memory operations.
 */
@Component
@ConditionalOnProperty(prefix = "vnova.memory.record", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MemoryAuthorizationService {

    private static final Logger log = LoggerFactory.getLogger(MemoryAuthorizationService.class);
    private final MemoryRecordProperties properties;
    private final PlatformEventDispatcher eventDispatcher;
    private final com.vnova.observability.event.EventIdGenerator idGenerator;
    private final com.vnova.observability.event.EventTimeProvider timeProvider;

    public MemoryAuthorizationService(
            MemoryRecordProperties properties,
            PlatformEventDispatcher eventDispatcher,
            com.vnova.observability.event.EventIdGenerator idGenerator,
            com.vnova.observability.event.EventTimeProvider timeProvider) {
        this.properties = properties;
        this.eventDispatcher = eventDispatcher;
        this.idGenerator = idGenerator;
        this.timeProvider = timeProvider;
    }

    public Mono<String> assertReadAccess(MemoryNamespace namespace) {
        return assertAccess(namespace, properties.getReadRoles(), "read");
    }

    public Mono<String> assertWriteAccess(MemoryNamespace namespace) {
        return assertAccess(namespace, properties.getWriteRoles(), "write");
    }

    private Mono<String> assertAccess(MemoryNamespace namespace, Iterable<String> requiredRoles, String operation) {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication())
                .filter(Authentication::isAuthenticated)
                .switchIfEmpty(Mono.error(new CoreException(
                        ErrorCodes.UNAUTHORIZED,
                        "Authentication is required",
                        HttpStatus.UNAUTHORIZED)))
                .flatMap(authentication -> {
                    Set<String> roles = extractRoles(authentication);
                    if (roles.isEmpty()) {
                        return Mono.error(new CoreException(
                                ErrorCodes.UNAUTHORIZED,
                                "Authentication authorities are required",
                                HttpStatus.UNAUTHORIZED));
                    }

                    boolean allowed = false;
                    for (String role : requiredRoles) {
                        if (roles.contains(role)) {
                            allowed = true;
                            break;
                        }
                    }
                    if (!allowed) {
                        return Mono.error(new MemoryRecordAccessDeniedException("Role permission denied for memory " + operation));
                    }

                    try {
                        assertNamespacePermission(namespace);
                    } catch (Exception e) {
                        return Mono.error(e);
                    }

                    String requestedTenantId = String.valueOf(authentication.getPrincipal());
                    return assertTenantOwnership(namespace, requestedTenantId);
                });
    }

    private Set<String> extractRoles(Authentication authentication) {
        Set<String> roles = new HashSet<>();
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (authority != null && authority.getAuthority() != null) {
                roles.add(authority.getAuthority());
            }
        }
        return roles;
    }

    private void assertNamespacePermission(MemoryNamespace namespace) {
        if (properties.getAllowedNamespacePrefixes() == null || properties.getAllowedNamespacePrefixes().isEmpty()) {
            return;
        }

        String canonical = namespace.canonical();
        for (String prefix : properties.getAllowedNamespacePrefixes()) {
            if (canonical.startsWith(prefix)) {
                return;
            }
        }

        throw new MemoryRecordAccessDeniedException(
                "Namespace permission denied for '" + canonical + "'");
    }

    private Mono<String> assertTenantOwnership(MemoryNamespace namespace, String requestedTenantId) {
        String actualTenantId = namespace.user();
        if (actualTenantId == null || actualTenantId.isBlank()) {
            return Mono.error(new IllegalArgumentException("namespace must include tenant user segment"));
        }

        if (!requestedTenantId.equals(actualTenantId)) {
            String entityId = namespace.canonical();
            log.warn(
                    "Security Alert: Cross-tenant memory access blocked. requestedTenantId={}, actualTenantId={}, entityId={}",
                    requestedTenantId, actualTenantId, entityId);

            return eventDispatcher.publish(ctx -> new TenantAccessViolationEvent(
                    entityId,
                    ctx.withTenantId(requestedTenantId),
                    actualTenantId,
                    requestedTenantId,
                    null,
                    idGenerator,
                    timeProvider))
                    .then(Mono.error(new MemoryRecordAccessDeniedException("Tenant mismatch for memory namespace access")));
        }
        return Mono.just(requestedTenantId);
    }
}
