package com.vnova.core.memory;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.contracts.memory.SessionContext;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.service.MemoryAssembler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MemoryAssembler — verifies turn mapping and SessionContext
 * population.
 */
class MemoryAssemblerTest {

    private MemoryAssembler assembler;

    @BeforeEach
    void setUp() {
        assembler = new MemoryAssembler();
    }

    @Test
    void shouldReturnEmptySnapshotForNoTurns() {
        MemorySnapshot snapshot = assembler.assemble("session-1", List.of());

        assertEquals("session-1", snapshot.sessionId());
        assertTrue(snapshot.recentTurns().isEmpty());

        SessionContext ctx = snapshot.sessionContext();
        assertNotNull(ctx, "SessionContext should never be null");
        assertEquals("session-1", ctx.sessionId());
        assertEquals(0, ctx.turnCount());
    }

    @Test
    void shouldMapTurnsToSummaries() {
        Instant t1 = Instant.parse("2026-01-01T10:00:00Z");
        Instant t2 = Instant.parse("2026-01-01T10:01:00Z");

        ConversationTurnEntity turn1 = createTurn("session-2", "user", "Hello", t1);
        ConversationTurnEntity turn2 = createTurn("session-2", "assistant", "Hi there!", t2);

        MemorySnapshot snapshot = assembler.assemble("session-2", List.of(turn1, turn2));

        assertEquals(2, snapshot.recentTurns().size());
        assertEquals("user", snapshot.recentTurns().get(0).role());
        assertEquals("Hello", snapshot.recentTurns().get(0).content());
        assertEquals(t1, snapshot.recentTurns().get(0).timestamp());
        assertEquals("assistant", snapshot.recentTurns().get(1).role());
        assertEquals("Hi there!", snapshot.recentTurns().get(1).content());
    }

    @Test
    void shouldPopulateSessionContextFromTurns() {
        Instant earliest = Instant.parse("2026-01-01T09:00:00Z");
        Instant later = Instant.parse("2026-01-01T09:05:00Z");

        ConversationTurnEntity turn1 = createTurn("session-3", "user", "First", earliest);
        ConversationTurnEntity turn2 = createTurn("session-3", "assistant", "Reply", later);

        MemorySnapshot snapshot = assembler.assemble("session-3", List.of(turn1, turn2));

        SessionContext ctx = snapshot.sessionContext();
        assertNotNull(ctx);
        assertEquals("session-3", ctx.sessionId());
        assertEquals(earliest, ctx.sessionStartedAt(), "sessionStartedAt should be the earliest turn timestamp");
        assertEquals(2, ctx.turnCount());
    }

    @Test
    void shouldLeaveUserIdAndTenantIdNullForNow() {
        ConversationTurnEntity turn = createTurn("session-4", "user", "Test", Instant.now());
        MemorySnapshot snapshot = assembler.assemble("session-4", List.of(turn));

        SessionContext ctx = snapshot.sessionContext();
        assertNull(ctx.userId(), "userId should be null until session management is wired");
        assertNull(ctx.tenantId(), "tenantId should be null until session management is wired");
    }

    // ── Helper ──

    private ConversationTurnEntity createTurn(String sessionId, String role, String content, Instant createdAt) {
        ConversationTurnEntity entity = new ConversationTurnEntity();
        entity.setTenantId("tenant-test");
        entity.setSessionId(sessionId);
        entity.setRole(role);
        entity.setContent(content);
        entity.setCreatedAt(createdAt);
        return entity;
    }
}
