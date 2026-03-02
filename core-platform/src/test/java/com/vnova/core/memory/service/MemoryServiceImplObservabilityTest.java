package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.event.MemoryEventPublisher;
import com.vnova.core.memory.event.MemoryOperationType;
import com.vnova.core.memory.guard.MemoryAccessValidator;
import com.vnova.core.memory.guard.ProtectedContextValidator;
import com.vnova.core.memory.policy.ContextPruningTrigger;
import com.vnova.core.memory.policy.ProtectedContextKeys;
import com.vnova.core.memory.policy.ProtectedContextProperties;
import com.vnova.core.memory.repository.ConversationRepository;
import com.vnova.core.memory.repository.MemoryRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.repository.UserMemoryRepository;
import com.vnova.core.memory.strategy.ContextTruncationStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemoryServiceImplObservabilityTest {

        @Mock
        private MemoryAccessValidator accessValidator;
        @Mock
        private ConversationRepository conversationRepository;
        @Mock
        private SessionRepository sessionRepository;
        @Mock
        private MemoryRepository memoryRepository;
        @Mock
        private UserMemoryRepository userMemoryRepository;
        @Mock
        private SessionMemoryService sessionMemoryService;
        @Mock
        private MemoryAssembler memoryAssembler;
        @Mock
        private ContextTruncationStrategy truncationStrategy;
        @Mock
        private ContextPruningTrigger pruningTrigger;
        @Mock
        private MemoryEventPublisher memoryEventPublisher;

        private MemoryServiceImpl memoryService;

        @BeforeEach
        void setUp() {
                ProtectedContextValidator protectedContextValidator = new ProtectedContextValidator(
                                new ProtectedContextKeys(new ProtectedContextProperties()));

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
                                20,
                                memoryEventPublisher);

                lenient().when(sessionMemoryService.getSession(any())).thenReturn(Mono.just("{}"));
                lenient().when(sessionMemoryService.createSession(any(), any())).thenReturn(Mono.just(true));
                lenient().when(sessionMemoryService.refreshTtl(any())).thenReturn(Mono.just(true));
                lenient().when(conversationRepository.save(any()))
                                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
                lenient().when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(any(), any()))
                                .thenReturn(Mono.empty());
                lenient().when(memoryRepository.save(any())).thenReturn(Mono.just(new MemorySnapshotEntity()));
                lenient().when(pruningTrigger.evaluateAndPrune(any()))
                                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        }

        @AfterEach
        void tearDown() {
                TenantContextHolder.clear();
        }

        @Test
        @DisplayName("loadSnapshot should publish READ success event")
        void loadSnapshotShouldPublishReadSuccessEvent() {
                String tenantId = "00000000-0000-0000-0000-000000000001";
                String sessionId = "10000000-0000-0000-0000-000000000001";
                UUID sessionUuid = UUID.fromString(sessionId);
                UUID tenantUuid = UUID.fromString(tenantId);

                SessionEntity session = new SessionEntity();
                session.setId(sessionUuid);
                session.setTenantId(tenantUuid);
                session.setStartedAt(Instant.now());
                session.setLastActiveAt(Instant.now());

                MemorySnapshot snapshot = org.mockito.Mockito.mock(MemorySnapshot.class);
                when(snapshot.contextMetadata()).thenReturn(Map.of("key", "value"));

                when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(tenantUuid, sessionUuid))
                                .thenReturn(Flux.empty());
                when(sessionRepository.findById(sessionUuid)).thenReturn(Mono.just(session));
                when(memoryAssembler.assemble(eq(sessionId), anyList(), eq(session), anyMap(), anyMap()))
                                .thenReturn(snapshot);
                when(truncationStrategy.truncate(snapshot, 20)).thenReturn(snapshot);
                when(pruningTrigger.evaluateAndPrune(snapshot)).thenReturn(Mono.just(snapshot));

                StepVerifier.create(withTenant(tenantId, memoryService.loadSnapshot(sessionId)))
                                .expectNext(snapshot)
                                .verifyComplete();

                verify(memoryEventPublisher).publishSuccess(tenantId, sessionId, MemoryOperationType.READ, 1);
                verify(memoryEventPublisher, never()).publishFailure(eq(tenantId), eq(sessionId),
                                eq(MemoryOperationType.READ), any());
        }

        @Test
        @DisplayName("saveTurn should publish WRITE failure event when operation fails")
        void saveTurnShouldPublishWriteFailureEvent() {
                String tenantId = "00000000-0000-0000-0000-000000000002";
                String sessionId = "10000000-0000-0000-0000-000000000002";
                UUID sessionUuid = UUID.fromString(sessionId);

                when(sessionRepository.findById(sessionUuid))
                                .thenReturn(Mono.error(new IllegalStateException("db down")));

                StepVerifier.create(withTenant(tenantId, memoryService.saveTurn(sessionId, "hello", "hi")))
                                .expectError(IllegalStateException.class)
                                .verify();

                verify(memoryEventPublisher).publishFailure(eq(tenantId), eq(sessionId), eq(MemoryOperationType.WRITE),
                                any(Throwable.class));
        }

        @Test
        @DisplayName("updateContext should publish UPDATE_CONTEXT success event")
        void updateContextShouldPublishSuccessEvent() {
                String tenantId = "00000000-0000-0000-0000-000000000003";
                String sessionId = "10000000-0000-0000-0000-000000000003";
                UUID sessionUuid = UUID.fromString(sessionId);
                UUID tenantUuid = UUID.fromString(tenantId);

                SessionEntity session = new SessionEntity();
                session.setId(sessionUuid);
                session.setTenantId(tenantUuid);

                MemorySnapshotEntity existing = new MemorySnapshotEntity();
                existing.setTenantId(tenantUuid);
                existing.setSessionId(sessionUuid);
                existing.setContext("{}");

                when(sessionRepository.findById(sessionUuid)).thenReturn(Mono.just(session));
                when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(tenantUuid, sessionUuid))
                                .thenReturn(Mono.just(existing));
                when(memoryRepository.save(any(MemorySnapshotEntity.class))).thenReturn(Mono.just(existing));

                StepVerifier.create(withTenant(tenantId, memoryService.updateContext(sessionId, Map.of("mode", "pro"))))
                                .verifyComplete();

                verify(memoryEventPublisher).publishSuccess(tenantId, sessionId, MemoryOperationType.UPDATE_CONTEXT, 1);
                verify(memoryEventPublisher, never()).publishFailure(eq(tenantId), eq(sessionId),
                                eq(MemoryOperationType.UPDATE_CONTEXT), any());
        }

        private <T> Mono<T> withTenant(String tenantId, Mono<T> publisher) {
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(tenantId, null,
                                List.of());
                return publisher.contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
        }
}
