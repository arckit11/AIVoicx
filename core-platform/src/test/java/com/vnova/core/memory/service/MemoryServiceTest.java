package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.memory.repository.ConversationRepository;
import com.vnova.core.memory.repository.MemoryRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.repository.UserMemoryRepository;
import com.vnova.core.memory.strategy.ContextTruncationStrategy;
import com.vnova.core.memory.event.MemoryEventPublisher;
import com.vnova.core.memory.guard.MemoryAccessValidator;
import com.vnova.core.memory.policy.ContextPruningTrigger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
        private MemoryEventPublisher memoryEventPublisher;
        @Mock
        private UserMemoryRepository userMemoryRepository;
        @Mock
        private SessionMemoryService sessionMemoryService;
        @Mock
        private MemoryAccessValidator accessValidator;
        @Mock
        private ContextPruningTrigger pruningTrigger;

        private MemoryServiceImpl memoryService;

        @BeforeEach
        void setUp() {
                com.vnova.core.memory.guard.ProtectedContextValidator protectedContextValidator = new com.vnova.core.memory.guard.ProtectedContextValidator(
                                new com.vnova.core.memory.policy.ProtectedContextKeys(
                                                new com.vnova.core.memory.policy.ProtectedContextProperties()));

                memoryService = new MemoryServiceImpl(
                                accessValidator,
                                conversationRepository,
                                sessionRepository,
                                memoryRepository,
                                userMemoryRepository,
                                sessionMemoryService,
                                memoryAssembler,
                                truncationStrategy,
                                pruningTrigger,
                                protectedContextValidator,
                                20);

                lenient().when(sessionMemoryService.refreshTtl(anyString())).thenReturn(Mono.empty());
                lenient().when(sessionMemoryService.getSession(anyString())).thenReturn(Mono.empty());
                lenient().when(sessionMemoryService.createSession(anyString(), anyString())).thenReturn(Mono.empty());
        }

        @AfterEach
        void tearDown() {
                TenantContextHolder.clear();
        }

        @Test
        void shouldThrowWhenTenantContextIsMissing() {
                StepVerifier.create(memoryService.loadSnapshot("s1"))
                                .expectErrorMessage("Tenant authentication missing from context")
                                .verify();

                verify(conversationRepository, never()).findByTenantIdAndSessionIdOrderByCreatedAtAsc(anyString(),
                                anyString());
        }

        @Test
        void shouldQueryWithEnforcedTenantId() {
                TenantContextHolder.set(new TenantContext("tenant_secured", "s1"));

                when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc("tenant_secured", "s1"))
                                .thenReturn(Flux.empty());
                when(sessionRepository.findBySessionId("s1"))
                                .thenReturn(Mono.empty());
                when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc("tenant_secured", "s1"))
                                .thenReturn(Mono.empty());
                when(memoryAssembler.assemble(any(), any(), any(), any(), any())).thenReturn(null);

                StepVerifier.create(memoryService.loadSnapshot("s1"))
                                .verifyComplete();

                verify(conversationRepository, times(1)).findByTenantIdAndSessionIdOrderByCreatedAtAsc("tenant_secured",
                                "s1");
        }
}
