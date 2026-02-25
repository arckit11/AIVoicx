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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MemoryServiceImpl using reactive constructs.
 */
class MemoryServiceImplTest {

    private MemoryServiceImpl memoryService;
    private InMemorySessionRepository sessionRepository;
    private InMemoryMemoryRepository memoryRepository;

    @BeforeEach
    void setUp() {
        InMemoryConversationRepository conversationRepo = new InMemoryConversationRepository();
        sessionRepository = new InMemorySessionRepository();
        memoryRepository = new InMemoryMemoryRepository();
        MemoryAssembler assembler = new MemoryAssembler();
        SlidingWindowStrategy strategy = new SlidingWindowStrategy();
        int maxTurns = 4;
        memoryService = new MemoryServiceImpl(conversationRepo, sessionRepository, memoryRepository,
                assembler, strategy, maxTurns);
    }

    @Test
    void shouldReturnEmptySnapshotForNewSession() {
        StepVerifier.create(memoryService.loadSnapshot("new-session"))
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

        StepVerifier.create(memoryService.loadSnapshot("s1"))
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

        StepVerifier.create(memoryService.loadSnapshot("s2"))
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

        StepVerifier.create(memoryService.loadSnapshot("s3"))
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

        StepVerifier.create(memoryService.loadSnapshot("session-a"))
                .assertNext(snapA -> {
                    assertEquals(2, snapA.recentTurns().size());
                    assertEquals("Hello A", snapA.recentTurns().get(0).content());
                })
                .verifyComplete();

        StepVerifier.create(memoryService.loadSnapshot("session-b"))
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
        SessionEntity session = new SessionEntity();
        session.setSessionId("s8");
        session.setUserId("user-42");
        session.setTenantId("tenant-abc");
        sessionRepository.save(session).block();

        memoryService.saveTurn("s8", "Hello", "Hi").block();

        StepVerifier.create(memoryService.loadSnapshot("s8"))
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

        StepVerifier.create(memoryService.loadSnapshot("s11"))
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

        StepVerifier.create(memoryService.loadSnapshot("s12"))
                .assertNext(snapshot -> {
                    assertEquals("prod-1", snapshot.contextMetadata().get("currentProductId"));
                    assertEquals("shoes", snapshot.contextMetadata().get("lastCategory"));
                })
                .verifyComplete();
    }
}
