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

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration-style unit test for MemoryServiceImpl.
 * Uses the real in-memory repositories, MemoryAssembler,
 * and SlidingWindowStrategy — no mocks, no Spring context.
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
        int maxTurns = 4; // small window for easy testing
        memoryService = new MemoryServiceImpl(conversationRepo, sessionRepository, memoryRepository,
                assembler, strategy, maxTurns);
    }

    @Test
    void shouldReturnEmptySnapshotForNewSession() {
        MemorySnapshot snapshot = memoryService.loadSnapshot("new-session");

        assertTrue(snapshot.recentTurns().isEmpty());
        assertNotNull(snapshot.sessionContext());
        assertEquals(0, snapshot.sessionContext().turnCount());
    }

    @Test
    void shouldSaveAndLoadTurns() {
        memoryService.saveTurn("s1", "Hello", "Hi there!");

        MemorySnapshot snapshot = memoryService.loadSnapshot("s1");

        assertEquals(2, snapshot.recentTurns().size());
        assertEquals("user", snapshot.recentTurns().get(0).role());
        assertEquals("Hello", snapshot.recentTurns().get(0).content());
        assertEquals("assistant", snapshot.recentTurns().get(1).role());
        assertEquals("Hi there!", snapshot.recentTurns().get(1).content());
    }

    @Test
    void shouldPopulateSessionContextAfterSave() {
        memoryService.saveTurn("s2", "Msg1", "Reply1");
        memoryService.saveTurn("s2", "Msg2", "Reply2");

        MemorySnapshot snapshot = memoryService.loadSnapshot("s2");

        SessionContext ctx = snapshot.sessionContext();
        assertNotNull(ctx);
        assertEquals("s2", ctx.sessionId());
        assertEquals(4, ctx.turnCount()); // 2 user + 2 assistant
        assertNotNull(ctx.sessionStartedAt());
    }

    @Test
    void shouldTruncateWhenExceedingMaxTurns() {
        // maxTurns = 4, so saving 3 rounds (6 turns) should truncate to 4
        memoryService.saveTurn("s3", "Msg1", "Reply1");
        memoryService.saveTurn("s3", "Msg2", "Reply2");
        memoryService.saveTurn("s3", "Msg3", "Reply3");

        MemorySnapshot snapshot = memoryService.loadSnapshot("s3");

        assertEquals(4, snapshot.recentTurns().size());
        assertEquals("Msg2", snapshot.recentTurns().get(0).content());
        assertEquals("Reply3", snapshot.recentTurns().get(3).content());
    }

    @Test
    void shouldPreserveSessionContextThroughTruncation() {
        memoryService.saveTurn("s4", "Msg1", "Reply1");
        memoryService.saveTurn("s4", "Msg2", "Reply2");
        memoryService.saveTurn("s4", "Msg3", "Reply3");

        MemorySnapshot snapshot = memoryService.loadSnapshot("s4");

        SessionContext ctx = snapshot.sessionContext();
        assertNotNull(ctx);
        assertEquals("s4", ctx.sessionId());
        assertEquals(6, ctx.turnCount());
    }

    @Test
    void shouldIsolateSessions() {
        memoryService.saveTurn("session-a", "Hello A", "Reply A");
        memoryService.saveTurn("session-b", "Hello B", "Reply B");

        MemorySnapshot snapA = memoryService.loadSnapshot("session-a");
        MemorySnapshot snapB = memoryService.loadSnapshot("session-b");

        assertEquals(2, snapA.recentTurns().size());
        assertEquals(2, snapB.recentTurns().size());
        assertEquals("Hello A", snapA.recentTurns().get(0).content());
        assertEquals("Hello B", snapB.recentTurns().get(0).content());
    }

    // ── New tests for Task #7312: Context Persistence Layer ──

    @Test
    void shouldUpsertSessionOnSaveTurn() {
        memoryService.saveTurn("s5", "Hello", "Hi");

        Optional<SessionEntity> session = sessionRepository.findBySessionId("s5");
        assertTrue(session.isPresent(), "Session should be created on first saveTurn");
        assertNotNull(session.get().getStartedAt());
        assertNotNull(session.get().getLastActiveAt());
    }

    @Test
    void shouldReuseExistingSessionOnSubsequentSaves() {
        memoryService.saveTurn("s6", "First", "Reply1");
        SessionEntity firstSave = sessionRepository.findBySessionId("s6").orElseThrow();
        var startedAt = firstSave.getStartedAt();

        memoryService.saveTurn("s6", "Second", "Reply2");
        SessionEntity secondSave = sessionRepository.findBySessionId("s6").orElseThrow();

        assertEquals(startedAt, secondSave.getStartedAt(), "startedAt should not change on subsequent saves");
    }

    @Test
    void shouldPersistSnapshotOnSaveTurn() {
        memoryService.saveTurn("s7", "Hello", "Hi");

        var snapshot = memoryRepository.findTopBySessionIdOrderByCreatedAtDesc("s7");
        assertTrue(snapshot.isPresent(), "A snapshot should be persisted on saveTurn");
        assertEquals("s7", snapshot.get().getSessionId());
        assertNotNull(snapshot.get().getContextJson());
    }

    @Test
    void shouldEnrichContextWithSessionDataOnLoad() {
        // Pre-create a session with userId and tenantId
        SessionEntity session = new SessionEntity();
        session.setSessionId("s8");
        session.setUserId("user-42");
        session.setTenantId("tenant-abc");
        sessionRepository.save(session);

        memoryService.saveTurn("s8", "Hello", "Hi");

        MemorySnapshot snapshot = memoryService.loadSnapshot("s8");
        SessionContext ctx = snapshot.sessionContext();

        assertEquals("user-42", ctx.userId(), "userId should come from persisted session");
        assertEquals("tenant-abc", ctx.tenantId(), "tenantId should come from persisted session");
    }
    // ── New tests for Task #7313: Orchestrator Context Injection ──

    @Test
    void shouldPropagateTenantIdViaSaveTurn() {
        memoryService.saveTurn("s9", "Hello", "Hi", "tenant-xyz");

        Optional<SessionEntity> session = sessionRepository.findBySessionId("s9");
        assertTrue(session.isPresent());
        assertEquals("tenant-xyz", session.get().getTenantId(), "tenantId should be set on session");
    }

    @Test
    void shouldEnrichContextWithTenantIdOnLoad() {
        memoryService.saveTurn("s10", "Hello", "Hi", "tenant-acme");

        MemorySnapshot snapshot = memoryService.loadSnapshot("s10");
        SessionContext ctx = snapshot.sessionContext();

        assertEquals("tenant-acme", ctx.tenantId(), "tenantId should propagate to SessionContext on load");
    }

    // ── New tests for Task #7315: Memory Feedback Loop ──

    @Test
    void shouldUpdateContextAndSurfaceOnLoad() {
        memoryService.saveTurn("s11", "Hello", "Hi");
        memoryService.updateContext("s11", Map.of("currentProductId", "prod-123"));

        MemorySnapshot snapshot = memoryService.loadSnapshot("s11");

        assertEquals("prod-123", snapshot.contextMetadata().get("currentProductId"),
                "Execution result should be available in contextMetadata on next load");
    }

    @Test
    void shouldMergeContextUpdates() {
        memoryService.saveTurn("s12", "Hello", "Hi");
        memoryService.updateContext("s12", Map.of("currentProductId", "prod-1"));
        memoryService.updateContext("s12", Map.of("lastCategory", "shoes"));

        MemorySnapshot snapshot = memoryService.loadSnapshot("s12");

        assertEquals("prod-1", snapshot.contextMetadata().get("currentProductId"),
                "First context update should be preserved");
        assertEquals("shoes", snapshot.contextMetadata().get("lastCategory"),
                "Second context update should be merged in");
    }

    @Test
    void shouldCarryForwardContextThroughSaveTurn() {
        memoryService.saveTurn("s13", "Hello", "Hi");
        memoryService.updateContext("s13", Map.of("currentProductId", "prod-456"));

        // Save another turn — context should still be there
        memoryService.saveTurn("s13", "Show details", "Here are the details");

        MemorySnapshot snapshot = memoryService.loadSnapshot("s13");

        assertEquals("prod-456", snapshot.contextMetadata().get("currentProductId"),
                "Context should survive through subsequent saveTurn calls");
    }
}
