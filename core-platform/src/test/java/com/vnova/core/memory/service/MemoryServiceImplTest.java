package com.vnova.core.memory.service;

import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.memory.guard.MemoryAccessValidator;
import com.vnova.core.memory.repository.InMemoryConversationRepository;
import com.vnova.core.memory.repository.InMemoryMemoryRepository;
import com.vnova.core.memory.repository.InMemorySessionRepository;
import com.vnova.core.memory.strategy.SlidingWindowStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MemoryServiceImplTest {

    private MemoryServiceImpl memoryService;
    private InMemoryConversationRepository conversationRepository;

    @BeforeEach
    void setUp() {
        conversationRepository = new InMemoryConversationRepository();
        InMemorySessionRepository sessionRepository = new InMemorySessionRepository();
        InMemoryMemoryRepository memoryRepository = new InMemoryMemoryRepository();
        MemoryAssembler memoryAssembler = new MemoryAssembler();
        SlidingWindowStrategy strategy = new SlidingWindowStrategy();

        SessionMemoryService sessionMemoryService = org.mockito.Mockito.mock(SessionMemoryService.class);
        org.mockito.Mockito.when(sessionMemoryService.createSession(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString())).thenReturn(Mono.just(true));
        org.mockito.Mockito.when(sessionMemoryService.refreshTtl(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Mono.just(true));

        MemoryAccessValidator accessValidator = new MemoryAccessValidator(
                org.mockito.Mockito.mock(EventPublisher.class));
        memoryService = new MemoryServiceImpl(
                accessValidator,
                conversationRepository,
                sessionRepository,
                memoryRepository,
                sessionMemoryService,
                memoryAssembler,
                strategy,
                10);
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void saveTurnShouldPersistUserAndAssistantTurns() {
        TenantContextHolder.set(new TenantContext("tenant-1", "s1"));

        StepVerifier.create(memoryService.saveTurn("s1", "Hello", "Hi there"))
                .verifyComplete();

        StepVerifier.create(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc("tenant-1", "s1")
                .collectList())
                .assertNext(turns -> {
                    assertEquals(2, turns.size());
                    assertEquals("user", turns.get(0).getRole());
                    assertEquals("assistant", turns.get(1).getRole());
                })
                .verifyComplete();
    }

    @Test
    void loadSnapshotShouldReturnSavedTurns() {
        TenantContextHolder.set(new TenantContext("tenant-2", "s2"));

        memoryService.saveTurn("s2", "Q1", "A1").block();

        StepVerifier.create(memoryService.loadSnapshot("s2"))
                .assertNext(snapshot -> assertEquals(2, snapshot.recentTurns().size()))
                .verifyComplete();
    }
}
