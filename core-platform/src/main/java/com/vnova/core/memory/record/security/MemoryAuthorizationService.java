package com.vnova.core.memory.record.security;

import com.vnova.core.memory.record.config.MemoryRecordProperties;
import com.vnova.core.memory.record.exception.MemoryRecordAccessDeniedException;
import com.vnova.core.memory.record.model.MemoryNamespace;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.Set;

/**
 * Role and namespace permission checks for memory operations.
 */
@Component
@ConditionalOnProperty(prefix = "vnova.memory.record", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MemoryAuthorizationService {

    private final MemoryRecordProperties properties;

    public MemoryAuthorizationService(MemoryRecordProperties properties) {
        this.properties = properties;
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
                .switchIfEmpty(Mono.error(new MemoryRecordAccessDeniedException("Authentication is required")))
                .map(authentication -> {
                    Set<String> roles = extractRoles(authentication);
                    if (roles.isEmpty()) {
                        // Keep backward compatibility with existing JWT behavior where authorities are
                        // empty and principal is tenantId.
                        roles.add("ROLE_MEMORY_ADMIN");
                    }

                    boolean allowed = false;
                    for (String role : requiredRoles) {
                        if (roles.contains(role)) {
                            allowed = true;
                            break;
                        }
                    }
                    if (!allowed) {
                        throw new MemoryRecordAccessDeniedException("Role permission denied for memory " + operation);
                    }

                    assertNamespacePermission(namespace);
                    return String.valueOf(authentication.getPrincipal());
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
}
