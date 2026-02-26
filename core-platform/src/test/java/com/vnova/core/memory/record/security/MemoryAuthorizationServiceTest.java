package com.vnova.core.memory.record.security;

import com.vnova.core.memory.record.config.MemoryRecordProperties;
import com.vnova.core.memory.record.exception.MemoryRecordAccessDeniedException;
import com.vnova.core.memory.record.model.MemoryNamespace;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MemoryAuthorizationServiceTest {

    @Test
    void allowsConfiguredWriteRole() {
        MemoryRecordProperties properties = new MemoryRecordProperties();
        MemoryAuthorizationService service = new MemoryAuthorizationService(properties);

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "tenant-1", "n/a", List.of(new SimpleGrantedAuthority("ROLE_MEMORY_WRITE")));

        assertDoesNotThrow(() -> service.assertWriteAccess(new MemoryNamespace("core", "agent", "session", null))
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth))
                .block());
    }

    @Test
    void deniesWhenRoleMissing() {
        MemoryRecordProperties properties = new MemoryRecordProperties();
        properties.setWriteRoles(List.of("ROLE_MEMORY_ADMIN"));
        MemoryAuthorizationService service = new MemoryAuthorizationService(properties);

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "tenant-1", "n/a", List.of(new SimpleGrantedAuthority("ROLE_MEMORY_WRITE")));

        assertThrows(MemoryRecordAccessDeniedException.class, () -> service
                .assertWriteAccess(new MemoryNamespace("core", "agent", "session", null))
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth))
                .block());
    }

    @Test
    void enforcesNamespacePrefixRestrictions() {
        MemoryRecordProperties properties = new MemoryRecordProperties();
        properties.setAllowedNamespacePrefixes(List.of("core:agent-a"));
        MemoryAuthorizationService service = new MemoryAuthorizationService(properties);

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "tenant-1", "n/a", List.of(new SimpleGrantedAuthority("ROLE_MEMORY_ADMIN")));

        assertThrows(MemoryRecordAccessDeniedException.class, () -> service
                .assertReadAccess(new MemoryNamespace("core", "agent-b", "session", null))
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth))
                .block());
    }
}
