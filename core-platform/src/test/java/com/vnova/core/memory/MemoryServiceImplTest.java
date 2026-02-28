package com.vnova.core.memory;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.contracts.memory.SessionContext;
import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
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

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MemoryServiceImpl using reactive constructs.
 */
class MemoryServiceImplTest {

    private static final String DEFAULT_TENANT = "test-tenant";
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

        sessionMemoryService = org.mockito.Mockito.mock(com.vnova.core.memory.service.SessionMemoryService.class);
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
        org.mockito.Mockito.when(userMemoryRepository.findById(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(reactor.core.publisher.Mono.empty());
        com.vnova.core.memory.policy.ContextPruningTrigger pruningTrigger = org.mockito.Mockito
                .mock(com.vnova.core.memory.policy.ContextPruningTrigger.class);
        org.mockito.Mockito.when(pruningTrigger.evaluateAndPrune(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> reactor.core.publisher.Mono.just(invocation.getArgument(0)));

        com.vnova.core.memory.guard.ProtectedContextValidator protectedContextValidator = new com.vnova.core.memory.guard.ProtectedContextValidator(
                new com.vnova.core.memory.policy.ProtectedContextKeys(
                        new com.vnova.core.memory.policy.ProtectedContextProperties()));

        memoryService = new MemoryServiceImpl(accessValidator, conversationRepo, sessionRepository, memoryRepository,
                userMemoryRepository, sessionMemoryService, assembler, strategy, pruningTrigger,
                protectedContextValidator, maxTurns);

        // Set default tenant context for tests that call saveTurn() directly
        TenantContextHolder.set(new TenantContext(DEFAULT_TENANT, "default-session"));
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void shouldReturnEmptySnapshotForNewSession() {
        StepVerifier.create(withTenant("t1", memoryService.loadSnapshot("new-session")))
                .assertNext(snapshot -> {
                    assertTrue(snapshot.recentTurns().isEmpty());
                    assertNotNull(snapshot.sessionContext());
                    assertEquals(0, snapshot.sessionContext().turnCount());
                })
                .verifyComplete();
    }

    @Test
    void shouldSaveAndLoadTurns() {
        memoryService.saveTurn("s1", "Hello", "Hi there!").block();

        StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot("s1")))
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
        memoryService.saveTurn("s2", "Msg1", "Reply1").block();
        memoryService.saveTurn("s2", "Msg2", "Reply2").block();

        StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot("s2")))
                .assertNext(snapshot -> {
                    SessionContext ctx = snapshot.sessionContext();
                    assertNotNull(ctx);
                    assertEquals("s2", ctx.sessionId());
                    assertEquals(4, ctx.turnCount());
                    assertNotNull(ctx.sessionStartedAt());
                })
                .verifyComplete();
    }

    @Test
    void shouldTruncateWhenExceedingMaxTurns() {
        memoryService.saveTurn("s3", "Msg1", "Reply1").block();
        memoryService.saveTurn("s3", "Msg2", "Reply2").block();
        memoryService.saveTurn("s3", "Msg3", "Reply3").block();

        StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot("s3")))
                .assertNext(snapshot -> {
                    assertEquals(4, snapshot.recentTurns().size());
                    assertEquals("Msg2", snapshot.recentTurns().get(0).content());
                    assertEquals("Reply3", snapshot.recentTurns().get(3).content());
                })
                .verifyComplete();
    }

    @Test
    void shouldIsolateSessions() {
        memoryService.saveTurn("session-a", "Hello A", "Reply A").block();
        memoryService.saveTurn("session-b", "Hello B", "Reply B").block();

        StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot("session-a")))
                .assertNext(snapA -> {
                    assertEquals(2, snapA.recentTurns().size());
                    assertEquals("Hello A", snapA.recentTurns().get(0).content());
                })
                .verifyComplete();

        StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot("session-b")))
                .assertNext(snapB -> {
                    assertEquals(2, snapB.recentTurns().size());
                    assertEquals("Hello B", snapB.recentTurns().get(0).content());
                })
                .verifyComplete();
    }

    @Test
    void shouldUpsertSessionOnSaveTurn() {
        memoryService.saveTurn("s5", "Hello", "Hi").block();

        StepVerifier.create(sessionRepository.findBySessionId("s5"))
                .assertNext(session -> {
                    assertNotNull(session.getStartedAt());
                    assertNotNull(session.getLastActiveAt());
                })
                .verifyComplete();
    }

    @Test
    void shouldPersistSnapshotOnSaveTurn() {
        memoryService.saveTurn("s7", "Hello", "Hi").block();

        StepVerifier.create(memoryRepository.findTopBySessionIdOrderByCreatedAtDesc("s7"))
                .assertNext(snapshot -> {
                    assertEquals("s7", snapshot.getSessionId());
                    assertNotNull(snapshot.getContextJson());
                })
                .verifyComplete();
    }

    @Test
    void shouldEnrichContextWithSessionDataOnLoad() {
        // Set tenant context to match the session we're about to create
        TenantContextHolder.clear();
        TenantContextHolder.set(new TenantContext("tenant-abc", "s8"));

        SessionEntity session = new SessionEntity();
        session.setSessionId("s8");
        session.setUserId("user-42");
        session.setTenantId("tenant-abc");
        sessionRepository.save(session).block();

        memoryService.saveTurn("s8", "Hello", "Hi").block();

        StepVerifier.create(withTenant("tenant-abc", memoryService.loadSnapshot("s8")))
                .assertNext(snapshot -> {
                    SessionContext ctx = snapshot.sessionContext();
                    assertEquals("user-42", ctx.userId());
                    assertEquals("tenant-abc", ctx.tenantId());
                })
                .verifyComplete();
    }

    @Test
    void shouldUpdateContextAndSurfaceOnLoad() {
        memoryService.saveTurn("s11", "Hello", "Hi").block();
        memoryService.updateContext("s11", Map.of("currentProductId", "prod-123")).block();

        StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot("s11")))
                .assertNext(snapshot -> {
                    assertEquals("prod-123", snapshot.contextMetadata().get("currentProductId"));
                })
                .verifyComplete();
    }

    @Test
    void shouldMergeContextUpdates() {
        memoryService.saveTurn("s12", "Hello", "Hi").block();
        memoryService.updateContext("s12", Map.of("currentProductId", "prod-1")).block();
        memoryService.updateContext("s12", Map.of("lastCategory", "shoes")).block();

        StepVerifier.create(withTenant(DEFAULT_TENANT, memoryService.loadSnapshot("s12")))
                .assertNext(snapshot -> {
                    assertEquals("prod-1", snapshot.contextMetadata().get("currentProductId"));
                    assertEquals("shoes", snapshot.contextMetadata().get("lastCategory"));
                })
                .verifyComplete();
    }

    private <T> reactor.core.publisher.Mono<T> withTenant(String tenantId, reactor.core.publisher.Mono<T> publisher) {
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                tenantId, null, java.util.List.of());
        return publisher.contextWrite(
                org.springframework.security.core.context.ReactiveSecurityContextHolder.withAuthentication(auth));
    }
}
