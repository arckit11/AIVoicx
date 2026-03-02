package com.vnova.core.memory;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.contracts.memory.SessionContext;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.InMemoryConversationRepository;
import com.vnova.core.memory.repository.InMemoryMemoryRepository;
import com.vnova.core.memory.repository.InMemorySessionRepository;
import com.vnova.core.memory.service.MemoryAssembler;
import com.vnova.core.memory.service.MemoryServiceImpl;
import com.vnova.core.memory.strategy.SlidingWindowStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MemoryServiceImpl using reactive constructs.
 */
class MemoryServiceImplTest {

        // Valid UUIDs for test identities
        private static final String DEFAULT_TENANT = "00000000-0000-0000-0000-000000000001";
        private static final String SESSION_1 = "10000000-0000-0000-0000-000000000001";
        private static final String SESSION_2 = "10000000-0000-0000-0000-000000000002";
        private static final String SESSION_3 = "10000000-0000-0000-0000-000000000003";
        private static final String SESSION_A = "10000000-0000-0000-0000-00000000000a";
        private static final String SESSION_B = "10000000-0000-0000-0000-00000000000b";
        private static final String SESSION_5 = "10000000-0000-0000-0000-000000000005";
        private static final String SESSION_7 = "10000000-0000-0000-0000-000000000007";
        private static final String SESSION_8 = "10000000-0000-0000-0000-000000000008";
        private static final String SESSION_11 = "10000000-0000-0000-0000-000000000011";
        private static final String SESSION_12 = "10000000-0000-0000-0000-000000000012";
        private static final String SESSION_NEW = "10000000-0000-0000-0000-ffffffffffff";
        private static final String TENANT_ABC = "00000000-0000-0000-0000-abcdefabcdef";
        private static final String USER_42 = "20000000-0000-0000-0000-000000000042";

        private MemoryServiceImpl memoryService;
        private InMemorySessionRepository sessionRepository;
        private InMemoryMemoryRepository memoryRepository;
        private com.vnova.core.memory.service.SessionMemoryService sessionMemoryService;

        @BeforeEach
        void setUp() {
                InMemoryConversationRepository conversationRepo = new InMemoryConversationRepository();
                sessionRepository = new InMemorySessionRepository();
                memoryRepository = new InMemoryMemoryRepository();
                MemoryAssembler assembler = new MemoryAssembler();
                SlidingWindowStrategy strategy = new SlidingWindowStrategy();
                int maxTurns = 4;

                sessionMemoryService = org.mockito.Mockito
                                .mock(com.vnova.core.memory.service.SessionMemoryService.class);
                org.mockito.Mockito.when(sessionMemoryService.getSession(org.mockito.ArgumentMatchers.anyString()))
                                .thenReturn(reactor.core.publisher.Mono.just("{}"));
                org.mockito.Mockito
                                .when(sessionMemoryService.createSession(org.mockito.ArgumentMatchers.anyString(),
                                                org.mockito.ArgumentMatchers.anyString()))
                                .thenReturn(reactor.core.publisher.Mono.just(true));
                org.mockito.Mockito.when(sessionMemoryService.refreshTtl(org.mockito.ArgumentMatchers.anyString()))
                                .thenReturn(reactor.core.publisher.Mono.just(true));

                com.vnova.core.memory.guard.MemoryAccessValidator accessValidator = org.mockito.Mockito
                                .mock(com.vnova.core.memory.guard.MemoryAccessValidator.class);
                com.vnova.core.memory.repository.UserMemoryRepository userMemoryRepository = org.mockito.Mockito
                                .mock(com.vnova.core.memory.repository.UserMemoryRepository.class);
                org.mockito.Mockito.when(userMemoryRepository.findById(org.mockito.ArgumentMatchers.any(UUID.class)))
                                .thenReturn(reactor.core.publisher.Mono.empty());
                com.vnova.core.memory.policy.ContextPruningTrigger pruningTrigger = org.mockito.Mockito
                                .mock(com.vnova.core.memory.policy.ContextPruningTrigger.class);
                org.mockito.Mockito.when(pruningTrigger.evaluateAndPrune(org.mockito.ArgumentMatchers.any()))
                                .thenAnswer(invocation -> reactor.core.publisher.Mono.just(invocation.getArgument(0)));

                com.vnova.core.memory.guard.ProtectedContextValidator protectedContextValidator = new com.vnova.core.memory.guard.ProtectedContextValidator(
                                new com.vnova.core.memory.policy.ProtectedContextKeys(
                                                new com.vnova.core.memory.policy.ProtectedContextProperties()));

                memoryService = new MemoryServiceImpl(accessValidator, conversationRepo, sessionRepository,
                                memoryRepository,
                                userMemoryRepository, sessionMemoryService, assembler, strategy, pruningTrigger,
                                protectedContextValidator, maxTurns);
        }

        @AfterEach
        void tearDown() {
        }

        @Test
        void shouldReturnEmptySnapshotForNewSession() {
                StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot(SESSION_NEW)))
                                .assertNext(snapshot -> {
                                        assertTrue(snapshot.recentTurns().isEmpty());
                                        assertNotNull(snapshot.sessionContext());
                                        assertEquals(0, snapshot.sessionContext().turnCount());
                                })
                                .verifyComplete();
        }

        @Test
        void shouldSaveAndLoadTurns() {
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_1, "Hello", "Hi there!")).block();

                StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot(SESSION_1)))
                                .assertNext(snapshot -> {
                                        assertEquals(2, snapshot.recentTurns().size());
                                        assertEquals("user", snapshot.recentTurns().get(0).role());
                                        assertEquals("Hello", snapshot.recentTurns().get(0).content());
                                        assertEquals("assistant", snapshot.recentTurns().get(1).role());
                                        assertEquals("Hi there!", snapshot.recentTurns().get(1).content());
                                })
                                .verifyComplete();
        }

        @Test
        void shouldPopulateSessionContextAfterSave() {
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_2, "Msg1", "Reply1")).block();
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_2, "Msg2", "Reply2")).block();

                StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot(SESSION_2)))
                                .assertNext(snapshot -> {
                                        SessionContext ctx = snapshot.sessionContext();
                                        assertNotNull(ctx);
                                        assertEquals(SESSION_2, ctx.sessionId());
                                        assertEquals(4, ctx.turnCount());
                                        assertNotNull(ctx.sessionStartedAt());
                                })
                                .verifyComplete();
        }

        @Test
        void shouldTruncateWhenExceedingMaxTurns() {
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_3, "Msg1", "Reply1")).block();
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_3, "Msg2", "Reply2")).block();
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_3, "Msg3", "Reply3")).block();

                StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot(SESSION_3)))
                                .assertNext(snapshot -> {
                                        assertEquals(4, snapshot.recentTurns().size());
                                        assertEquals("Msg2", snapshot.recentTurns().get(0).content());
                                        assertEquals("Reply3", snapshot.recentTurns().get(3).content());
                                })
                                .verifyComplete();
        }

        @Test
        void shouldIsolateSessions() {
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_A, "Hello A", "Reply A")).block();
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_B, "Hello B", "Reply B")).block();

                StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot(SESSION_A)))
                                .assertNext(snapA -> {
                                        assertEquals(2, snapA.recentTurns().size());
                                        assertEquals("Hello A", snapA.recentTurns().get(0).content());
                                })
                                .verifyComplete();

                StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot(SESSION_B)))
                                .assertNext(snapB -> {
                                        assertEquals(2, snapB.recentTurns().size());
                                        assertEquals("Hello B", snapB.recentTurns().get(0).content());
                                })
                                .verifyComplete();
        }

        @Test
        void shouldUpsertSessionOnSaveTurn() {
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_5, "Hello", "Hi")).block();

                StepVerifier.create(sessionRepository.findById(UUID.fromString(SESSION_5)))
                                .assertNext(session -> {
                                        assertNotNull(session.getStartedAt());
                                        assertNotNull(session.getLastActiveAt());
                                })
                                .verifyComplete();
        }

        @Test
        void shouldPersistSnapshotOnSaveTurn() {
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_7, "Hello", "Hi")).block();

                StepVerifier.create(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(
                                UUID.fromString(DEFAULT_TENANT), UUID.fromString(SESSION_7)))
                                .assertNext(snapshot -> {
                                        assertEquals(UUID.fromString(SESSION_7), snapshot.getSessionId());
                                        assertNotNull(snapshot.getContext());
                                })
                                .verifyComplete();
        }

        @Test
        void shouldEnrichContextWithSessionDataOnLoad() {
                SessionEntity session = new SessionEntity();
                session.setId(UUID.fromString(SESSION_8));
                session.setUserId(UUID.fromString(USER_42));
                session.setTenantId(UUID.fromString(TENANT_ABC));
                sessionRepository.save(session).block();

                withTenant(TENANT_ABC, memoryService.saveTurn(SESSION_8, "Hello", "Hi")).block();

                StepVerifier.create(withTenant(TENANT_ABC, memoryService.loadSnapshot(SESSION_8)))
                                .assertNext(snapshot -> {
                                        SessionContext ctx = snapshot.sessionContext();
                                        assertEquals(USER_42, ctx.userId());
                                        assertEquals(TENANT_ABC, ctx.tenantId());
                                })
                                .verifyComplete();
        }

        @Test
        void shouldUpdateContextAndSurfaceOnLoad() {
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_11, "Hello", "Hi")).block();
                withTenant(DEFAULT_TENANT,
                                memoryService.updateContext(SESSION_11, Map.of("currentProductId", "prod-123")))
                                .block();

                StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot(SESSION_11)))
                                .assertNext(snapshot -> {
                                        assertEquals("prod-123", snapshot.contextMetadata().get("currentProductId"));
                                })
                                .verifyComplete();
        }

        @Test
        void shouldMergeContextUpdates() {
                withTenant(DEFAULT_TENANT, memoryService.saveTurn(SESSION_12, "Hello", "Hi")).block();
                withTenant(DEFAULT_TENANT,
                                memoryService.updateContext(SESSION_12, Map.of("currentProductId", "prod-1")))
                                .block();
                withTenant(DEFAULT_TENANT, memoryService.updateContext(SESSION_12, Map.of("lastCategory", "shoes")))
                                .block();

                StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot(SESSION_12)))
                                .assertNext(snapshot -> {
                                        assertEquals("prod-1", snapshot.contextMetadata().get("currentProductId"));
                                        assertEquals("shoes", snapshot.contextMetadata().get("lastCategory"));
                                })
                                .verifyComplete();
        }

        private <T> reactor.core.publisher.Mono<T> withTenant(String tenantId,
                        reactor.core.publisher.Mono<T> publisher) {
                org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                                tenantId, null, java.util.List.of());
                return publisher.contextWrite(
                                org.springframework.security.core.context.ReactiveSecurityContextHolder
                                                .withAuthentication(auth));
        }
}
