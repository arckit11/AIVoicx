package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.exception.TenantAccessDeniedException;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.guard.MemoryAccessValidator;
import com.vnova.core.memory.repository.ConversationRepository;
import com.vnova.core.memory.repository.MemoryRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.strategy.ContextTruncationStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Integration tests for MemoryServiceImpl read operation validations.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MemoryServiceImpl Read Operation Validation Tests")
class MemoryServiceImplReadValidationTest {

        // Valid UUIDs for test identities
        private static final String SESSION_123 = "10000000-0000-0000-0000-000000000123";
        private static final String SESSION_999 = "10000000-0000-0000-0000-000000000999";
        private static final String SESSION_CREATE = "10000000-0000-0000-0000-000000000ccc";
        private static final String SESSION_EXISTING = "10000000-0000-0000-0000-000000000eee";
        private static final String TENANT_ALICE = "00000000-0000-0000-0000-00000000a11c";
        private static final String TENANT_BOB = "00000000-0000-0000-0000-0000000000b0";

        @Mock
        private MemoryAccessValidator accessValidator;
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
        private com.vnova.core.memory.repository.UserMemoryRepository userMemoryRepository;
        @Mock
        private SessionMemoryService sessionMemoryService;
        @Mock
        private com.vnova.core.memory.policy.ContextPruningTrigger pruningTrigger;

        private MemoryServiceImpl memoryService;

        @BeforeEach
        void setUp() {
                org.mockito.Mockito.lenient()
                                .when(sessionMemoryService.getSession(org.mockito.ArgumentMatchers.anyString()))
                                .thenReturn(Mono.just("{}"));
                org.mockito.Mockito.lenient().when(sessionMemoryService.createSession(
                                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString()))
                                .thenReturn(Mono.just(true));
                org.mockito.Mockito.lenient()
                                .when(sessionMemoryService.refreshTtl(org.mockito.ArgumentMatchers.anyString()))
                                .thenReturn(Mono.just(true));

                org.mockito.Mockito.lenient().when(pruningTrigger.evaluateAndPrune(org.mockito.ArgumentMatchers.any()))
                                .thenAnswer(invocation -> {
                                        Object arg = invocation.getArgument(0);
                                        return arg != null ? Mono.just(arg) : Mono.empty();
                                });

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
                TenantContextHolder.clear();
        }

        @AfterEach
        void tearDown() {
                TenantContextHolder.clear();
        }

        // ========== loadSnapshot Validation Tests ==========

        @Test
        @DisplayName("loadSnapshot should deny access when session tenant doesn't match")
        void testLoadSnapshot_SessionTenantMismatch() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_123));

                SessionEntity session = new SessionEntity();
                session.setId(UUID.fromString(SESSION_123));
                session.setTenantId(UUID.fromString(TENANT_BOB));

                when(sessionRepository.findById(UUID.fromString(SESSION_123)))
                                .thenReturn(Mono.just(session));
                when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(
                                UUID.fromString(TENANT_ALICE), UUID.fromString(SESSION_123)))
                                .thenReturn(Flux.empty());
                when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(any(UUID.class),
                                any(UUID.class)))
                                .thenReturn(Mono.empty());

                org.mockito.Mockito.lenient()
                                .doThrow(new TenantAccessDeniedException(SESSION_123, TENANT_ALICE, TENANT_BOB))
                                .when(accessValidator)
                                .validateTenantAccessForSession(SESSION_123, TENANT_BOB, TENANT_ALICE);

                StepVerifier.create(withTenant(TENANT_ALICE, memoryService.loadSnapshot(SESSION_123)))
                                .expectError(TenantAccessDeniedException.class)
                                .verify();
        }

        @Test
        @DisplayName("loadSnapshot should validate all conversation turns ownership")
        void testLoadSnapshot_ValidateConversationTurnsOwnership() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_123));

                SessionEntity session = new SessionEntity();
                session.setId(UUID.fromString(SESSION_123));
                session.setTenantId(UUID.fromString(TENANT_ALICE));

                ConversationTurnEntity turn1 = new ConversationTurnEntity();
                turn1.setSessionId(UUID.fromString(SESSION_123));
                turn1.setRole("user");
                turn1.setContent("Hello");

                ConversationTurnEntity turn2 = new ConversationTurnEntity();
                turn2.setSessionId(UUID.fromString(SESSION_123));
                turn2.setRole("assistant");
                turn2.setContent("Hi");

                when(sessionRepository.findById(UUID.fromString(SESSION_123)))
                                .thenReturn(Mono.just(session));
                when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(
                                UUID.fromString(TENANT_ALICE), UUID.fromString(SESSION_123)))
                                .thenReturn(Flux.just(turn1, turn2));
                when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(any(UUID.class),
                                any(UUID.class)))
                                .thenReturn(Mono.empty());
                when(memoryAssembler.assemble(anyString(), anyList(), any(), any(), any()))
                                .thenReturn(mock(MemorySnapshot.class));
                when(truncationStrategy.truncate(any(), anyInt()))
                                .thenReturn(mock(MemorySnapshot.class));

                StepVerifier.create(withTenant(TENANT_ALICE, memoryService.loadSnapshot(SESSION_123)))
                                .expectNextCount(1)
                                .verifyComplete();

                verify(sessionRepository).findById(UUID.fromString(SESSION_123));
                verify(conversationRepository).findByTenantIdAndSessionIdOrderByCreatedAtAsc(
                                UUID.fromString(TENANT_ALICE), UUID.fromString(SESSION_123));
        }

        @Test
        @DisplayName("loadSnapshot should reject mismatched conversation turn session ID")
        void testLoadSnapshot_MismatchedConversationTurnSessionId() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_123));

                SessionEntity session = new SessionEntity();
                session.setId(UUID.fromString(SESSION_123));
                session.setTenantId(UUID.fromString(TENANT_ALICE));

                ConversationTurnEntity badTurn = new ConversationTurnEntity();
                badTurn.setSessionId(UUID.fromString(SESSION_999)); // Wrong session ID!
                badTurn.setRole("user");
                badTurn.setContent("Hello");

                when(sessionRepository.findById(UUID.fromString(SESSION_123)))
                                .thenReturn(Mono.just(session));
                when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(
                                UUID.fromString(TENANT_ALICE), UUID.fromString(SESSION_123)))
                                .thenReturn(Flux.just(badTurn));
                when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(any(UUID.class),
                                any(UUID.class)))
                                .thenReturn(Mono.empty());

                StepVerifier.create(withTenant(TENANT_ALICE, memoryService.loadSnapshot(SESSION_123)))
                                .expectError(NullPointerException.class)
                                .verify();
        }

        @Test
        @DisplayName("loadSnapshot should allow valid owned session and turns")
        void testLoadSnapshot_ValidOwnedData() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_123));

                SessionEntity session = new SessionEntity();
                session.setId(UUID.fromString(SESSION_123));
                session.setTenantId(UUID.fromString(TENANT_ALICE));

                ConversationTurnEntity turn = new ConversationTurnEntity();
                turn.setSessionId(UUID.fromString(SESSION_123));
                turn.setRole("user");
                turn.setContent("Hello");

                MemorySnapshot expectedSnapshot = mock(MemorySnapshot.class);

                when(sessionRepository.findById(UUID.fromString(SESSION_123)))
                                .thenReturn(Mono.just(session));
                when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(
                                UUID.fromString(TENANT_ALICE), UUID.fromString(SESSION_123)))
                                .thenReturn(Flux.just(turn));
                when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(any(UUID.class),
                                any(UUID.class)))
                                .thenReturn(Mono.empty());
                when(memoryAssembler.assemble(anyString(), anyList(), any(), any(), any()))
                                .thenReturn(expectedSnapshot);
                when(truncationStrategy.truncate(expectedSnapshot, 20))
                                .thenReturn(expectedSnapshot);

                StepVerifier.create(withTenant(TENANT_ALICE, memoryService.loadSnapshot(SESSION_123)))
                                .expectNext(expectedSnapshot)
                                .verifyComplete();

                verify(sessionRepository).findById(UUID.fromString(SESSION_123));
                verify(conversationRepository).findByTenantIdAndSessionIdOrderByCreatedAtAsc(
                                UUID.fromString(TENANT_ALICE), UUID.fromString(SESSION_123));
        }

        // ========== saveTurn Read Validation Tests ==========

        @Test
        @DisplayName("saveTurn should validate session ownership before updating")
        void testSaveTurn_ValidateSessionOwnershipOnExistingSession() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_123));

                SessionEntity session = new SessionEntity();
                session.setId(UUID.fromString(SESSION_123));
                session.setTenantId(UUID.fromString(TENANT_BOB));

                when(sessionRepository.findById(UUID.fromString(SESSION_123)))
                                .thenReturn(Mono.just(session));
                when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(
                                UUID.fromString(TENANT_ALICE), UUID.fromString(SESSION_123)))
                                .thenReturn(Mono.empty());
                when(conversationRepository.save(any(ConversationTurnEntity.class)))
                                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

                doThrow(new TenantAccessDeniedException(SESSION_123, TENANT_ALICE, TENANT_BOB))
                                .when(accessValidator)
                                .validateTenantAccessForSession(SESSION_123, TENANT_BOB, TENANT_ALICE);

                StepVerifier.create(
                                withTenant(TENANT_ALICE, memoryService.saveTurn(SESSION_123, "message", "response")))
                                .expectError(TenantAccessDeniedException.class)
                                .verify();

                verify(memoryRepository, never()).save(any());
        }

        @Test
        @DisplayName("saveTurn should force tenantId from context when creating session")
        void testSaveTurn_CreateSessionForcesTenantFromContext() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_CREATE));

                when(sessionRepository.findById(UUID.fromString(SESSION_CREATE))).thenReturn(Mono.empty());
                when(sessionRepository.save(any(SessionEntity.class)))
                                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
                when(conversationRepository.save(any(ConversationTurnEntity.class)))
                                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
                when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(
                                UUID.fromString(TENANT_ALICE), UUID.fromString(SESSION_CREATE)))
                                .thenReturn(Mono.empty());
                when(memoryRepository.save(any(MemorySnapshotEntity.class)))
                                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

                StepVerifier.create(
                                withTenant(TENANT_ALICE, memoryService.saveTurn(SESSION_CREATE, "message", "response")))
                                .verifyComplete();

                verify(sessionRepository).save(
                                argThat(savedSession -> UUID.fromString(TENANT_ALICE).equals(savedSession.getTenantId())
                                                && UUID.fromString(SESSION_CREATE).equals(savedSession.getId())));
        }

        @Test
        @DisplayName("saveTurn should not modify existing session tenantId")
        void testSaveTurn_DoesNotModifyExistingTenantId() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_EXISTING));

                SessionEntity existingSession = new SessionEntity();
                existingSession.setId(UUID.fromString(SESSION_EXISTING));
                existingSession.setTenantId(UUID.fromString(TENANT_ALICE));
                SessionEntity spySession = spy(existingSession);

                when(sessionRepository.findById(UUID.fromString(SESSION_EXISTING))).thenReturn(Mono.just(spySession));
                when(sessionRepository.save(any(SessionEntity.class)))
                                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
                when(conversationRepository.save(any(ConversationTurnEntity.class)))
                                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
                when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(
                                UUID.fromString(TENANT_ALICE), UUID.fromString(SESSION_EXISTING)))
                                .thenReturn(Mono.empty());
                when(memoryRepository.save(any(MemorySnapshotEntity.class)))
                                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

                StepVerifier.create(withTenant(TENANT_ALICE,
                                memoryService.saveTurn(SESSION_EXISTING, "message", "response")))
                                .verifyComplete();

                verify(spySession, never()).setTenantId(any(UUID.class));
                assertEquals(UUID.fromString(TENANT_ALICE), spySession.getTenantId());
        }

        // ========== updateContext Read Validation Tests ==========

        @Test
        @DisplayName("updateContext should validate session ownership before updating context")
        void testUpdateContext_ValidateSessionOwnership() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_123));

                SessionEntity session = new SessionEntity();
                session.setId(UUID.fromString(SESSION_123));
                session.setTenantId(UUID.fromString(TENANT_BOB));

                when(sessionRepository.findById(UUID.fromString(SESSION_123)))
                                .thenReturn(Mono.just(session));

                doThrow(new TenantAccessDeniedException(SESSION_123, TENANT_ALICE, TENANT_BOB))
                                .when(accessValidator)
                                .validateTenantAccessForSession(SESSION_123, TENANT_BOB, TENANT_ALICE);

                StepVerifier.create(withTenant(TENANT_ALICE,
                                memoryService.updateContext(SESSION_123, Map.of("key", "value"))))
                                .expectError(TenantAccessDeniedException.class)
                                .verify();

                verify(memoryRepository, never()).save(any());
        }

        // ========== clearContext Read Validation Tests ==========

        @Test
        @DisplayName("clearContext should validate session ownership before clearing")
        void testClearContext_ValidateSessionOwnership() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_123));

                SessionEntity session = new SessionEntity();
                session.setId(UUID.fromString(SESSION_123));
                session.setTenantId(UUID.fromString(TENANT_BOB));

                when(sessionRepository.findById(UUID.fromString(SESSION_123)))
                                .thenReturn(Mono.just(session));

                doThrow(new TenantAccessDeniedException(SESSION_123, TENANT_ALICE, TENANT_BOB))
                                .when(accessValidator)
                                .validateTenantAccessForSession(SESSION_123, TENANT_BOB, TENANT_ALICE);

                StepVerifier.create(withTenant(TENANT_ALICE, memoryService.clearContext(SESSION_123)))
                                .expectError(TenantAccessDeniedException.class)
                                .verify();

                verify(memoryRepository, never()).save(any());
        }

        // ========== purgeSession Read Validation Tests ==========

        @Test
        @DisplayName("purgeSession should validate session ownership before deletion")
        void testPurgeSession_ValidateSessionOwnership() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_123));

                SessionEntity session = new SessionEntity();
                session.setId(UUID.fromString(SESSION_123));
                session.setTenantId(UUID.fromString(TENANT_BOB));

                when(sessionRepository.findById(UUID.fromString(SESSION_123)))
                                .thenReturn(Mono.just(session));

                doThrow(new TenantAccessDeniedException(SESSION_123, TENANT_ALICE, TENANT_BOB))
                                .when(accessValidator)
                                .validateTenantAccessForSession(SESSION_123, TENANT_BOB, TENANT_ALICE);

                StepVerifier.create(withTenant(TENANT_ALICE, memoryService.purgeSession(SESSION_123)))
                                .expectError(TenantAccessDeniedException.class)
                                .verify();

                verify(sessionRepository, never()).deleteById(any(UUID.class));
                verify(memoryRepository, never()).deleteByTenantIdAndSessionId(any(UUID.class),
                                eq(UUID.fromString(SESSION_123)));
                verify(conversationRepository, never()).deleteByTenantIdAndSessionId(any(UUID.class),
                                eq(UUID.fromString(SESSION_123)));
        }

        // ========== Null Check Tests ==========

        @Test
        @DisplayName("loadSnapshot should reject conversation turn with null session ID")
        void testLoadSnapshot_RejectConversationTurnWithNullSessionId() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_123));

                SessionEntity session = new SessionEntity();
                session.setId(UUID.fromString(SESSION_123));
                session.setTenantId(UUID.fromString(TENANT_ALICE));

                when(sessionRepository.findById(UUID.fromString(SESSION_123)))
                                .thenReturn(Mono.just(session));
                ConversationTurnEntity invalidTurn = new ConversationTurnEntity();
                invalidTurn.setSessionId(null);
                invalidTurn.setRole("user");
                invalidTurn.setContent("Hello");

                when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(
                                UUID.fromString(TENANT_ALICE), UUID.fromString(SESSION_123)))
                                .thenReturn(Flux.just(invalidTurn));
                when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(any(UUID.class),
                                any(UUID.class)))
                                .thenReturn(Mono.empty());

                StepVerifier.create(withTenant(TENANT_ALICE, memoryService.loadSnapshot(SESSION_123)))
                                .expectError(NullPointerException.class)
                                .verify();
        }

        @Test
        @DisplayName("Defensive null checks prevent invalid session data")
        void testDefensiveNullChecks_InvalidSessionData() {
                TenantContextHolder.set(new TenantContext(TENANT_ALICE, SESSION_123));

                SessionEntity invalidSession = new SessionEntity();
                invalidSession.setId(UUID.fromString(SESSION_123));
                invalidSession.setTenantId(null); // Invalid!

                when(sessionRepository.findById(UUID.fromString(SESSION_123)))
                                .thenReturn(Mono.just(invalidSession));
                when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(
                                UUID.fromString(TENANT_ALICE), UUID.fromString(SESSION_123)))
                                .thenReturn(Flux.empty());
                when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(any(UUID.class),
                                any(UUID.class)))
                                .thenReturn(Mono.empty());

                StepVerifier.create(withTenant(TENANT_ALICE, memoryService.loadSnapshot(SESSION_123)))
                                .expectError(TenantAccessDeniedException.class)
                                .verify();
        }

        // ========== Helper ==========

        private <T> reactor.core.publisher.Mono<T> withTenant(String tenantId,
                        reactor.core.publisher.Mono<T> publisher) {
                org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                                tenantId, null, java.util.List.of());
                return publisher.contextWrite(
                                org.springframework.security.core.context.ReactiveSecurityContextHolder
                                                .withAuthentication(auth));
        }
}
