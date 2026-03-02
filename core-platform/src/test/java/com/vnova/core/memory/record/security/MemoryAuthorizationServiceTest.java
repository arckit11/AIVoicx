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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.events.TenantAccessViolationEvent;
import static org.mockito.ArgumentMatchers.argThat;

class MemoryAuthorizationServiceTest {

    @Test
    void allowsConfiguredWriteRole() {
        MemoryRecordProperties properties = new MemoryRecordProperties();
        EventPublisher eventPublisher = mock(EventPublisher.class);
        MemoryAuthorizationService service = new MemoryAuthorizationService(properties, eventPublisher);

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
        EventPublisher eventPublisher = mock(EventPublisher.class);
        MemoryAuthorizationService service = new MemoryAuthorizationService(properties, eventPublisher);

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
        EventPublisher eventPublisher = mock(EventPublisher.class);
        MemoryAuthorizationService service = new MemoryAuthorizationService(properties, eventPublisher);

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "tenant-1", "n/a", List.of(new SimpleGrantedAuthority("ROLE_MEMORY_ADMIN")));

        assertThrows(MemoryRecordAccessDeniedException.class, () -> service
                .assertReadAccess(new MemoryNamespace("core", "agent-b", "session", null))
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth))
                .block());
    }

    @Test
    void deniesCrossTenantNamespaceUserMismatchAndEmitsEvent() {
        MemoryRecordProperties properties = new MemoryRecordProperties();
        EventPublisher eventPublisher = mock(EventPublisher.class);
        MemoryAuthorizationService service = new MemoryAuthorizationService(properties, eventPublisher);

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "tenant-a", "n/a", List.of(new SimpleGrantedAuthority("ROLE_MEMORY_ADMIN")));

        assertThrows(MemoryRecordAccessDeniedException.class, () -> service
                .assertReadAccess(new MemoryNamespace("core", "agent", "session", "tenant-b"))
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth))
                .block());

        verify(eventPublisher).publish(argThat(event -> event instanceof TenantAccessViolationEvent tv
                && "core:agent:session:tenant-b".equals(tv.getEntityId())
                && "tenant-a".equals(tv.getRequestedTenantId())
                && "tenant-b".equals(tv.getActualTenantId())
                && "tenant-a".equals(tv.getTenantId())));
    }
}
