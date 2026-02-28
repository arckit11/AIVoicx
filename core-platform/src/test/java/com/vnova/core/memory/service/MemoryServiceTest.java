package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.guard.MemoryAccessValidator;
import com.vnova.core.memory.repository.ConversationRepository;
import com.vnova.core.memory.repository.MemoryRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.strategy.ContextTruncationStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemoryServiceTest {

    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private SessionRepository sessionRepository;
    @Mock
    private MemoryRepository memoryRepository;
    @Mock
    private MemoryAssembler memoryAssembler;
    @Mock
    private ContextTruncationStrategy truncationStrategy;
    @Mock
    private SessionMemoryService sessionMemoryService;

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void shouldFailWhenTenantContextIsMissing() {
        MemoryAccessValidator accessValidator = new MemoryAccessValidator(org.mockito.Mockito.mock(EventPublisher.class));
        MemoryServiceImpl memoryService = new MemoryServiceImpl(
                accessValidator,
                conversationRepository,
                sessionRepository,
                memoryRepository,
                sessionMemoryService,
                memoryAssembler,
                truncationStrategy,
                20);

        StepVerifier.create(memoryService.loadSnapshot("s1"))
                .expectError(IllegalStateException.class)
                .verify();
    }

    @Test
    void shouldQuerySessionScopedData() {
        TenantContextHolder.set(new TenantContext("tenant-secured", "s1"));
        MemoryAccessValidator accessValidator = new MemoryAccessValidator(org.mockito.Mockito.mock(EventPublisher.class));
        MemoryServiceImpl memoryService = new MemoryServiceImpl(
                accessValidator,
                conversationRepository,
                sessionRepository,
                memoryRepository,
                sessionMemoryService,
                memoryAssembler,
                truncationStrategy,
                20);

        SessionEntity session = new SessionEntity();
        session.setSessionId("s1");
        session.setTenantId("tenant-secured");
        MemorySnapshot snapshot = org.mockito.Mockito.mock(MemorySnapshot.class);

        when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc("tenant-secured", "s1"))
                .thenReturn(Flux.empty());
        when(sessionRepository.findBySessionId("s1")).thenReturn(Mono.just(session));
        when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc("tenant-secured", "s1"))
                .thenReturn(Mono.empty());
        when(memoryAssembler.assemble(eq("s1"), any(), eq(session), eq(Map.of()))).thenReturn(snapshot);
        when(truncationStrategy.truncate(eq(snapshot), anyInt())).thenReturn(snapshot);

        StepVerifier.create(memoryService.loadSnapshot("s1"))
                .expectNext(snapshot)
                .verifyComplete();

        verify(conversationRepository).findByTenantIdAndSessionIdOrderByCreatedAtAsc("tenant-secured", "s1");
        verify(sessionRepository).findBySessionId("s1");
        verify(memoryRepository).findTopByTenantIdAndSessionIdOrderByCreatedAtDesc("tenant-secured", "s1");
    }
}
