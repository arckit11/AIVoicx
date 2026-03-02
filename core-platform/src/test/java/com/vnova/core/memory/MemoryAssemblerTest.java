package com.vnova.core.memory;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.contracts.memory.SessionContext;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.service.MemoryAssembler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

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
        String sid = "10000000-0000-0000-0000-000000000001";
        MemorySnapshot snapshot = assembler.assemble(sid, List.of());

        assertEquals(sid, snapshot.sessionId());
        assertTrue(snapshot.recentTurns().isEmpty());

        SessionContext ctx = snapshot.sessionContext();
        assertNotNull(ctx, "SessionContext should never be null");
        assertEquals(sid, ctx.sessionId());
        assertEquals(0, ctx.turnCount());
    }

    @Test
    void shouldMapTurnsToSummaries() {
        String sid = "10000000-0000-0000-0000-000000000002";
        Instant t1 = Instant.parse("2026-01-01T10:00:00Z");
        Instant t2 = Instant.parse("2026-01-01T10:01:00Z");

        ConversationTurnEntity turn1 = createTurn(sid, "user", "Hello", t1);
        ConversationTurnEntity turn2 = createTurn(sid, "assistant", "Hi there!", t2);

        MemorySnapshot snapshot = assembler.assemble(sid, List.of(turn1, turn2));

        assertEquals(2, snapshot.recentTurns().size());
        assertEquals("user", snapshot.recentTurns().get(0).role());
        assertEquals("Hello", snapshot.recentTurns().get(0).content());
        assertEquals(t1, snapshot.recentTurns().get(0).timestamp());
        assertEquals("assistant", snapshot.recentTurns().get(1).role());
        assertEquals("Hi there!", snapshot.recentTurns().get(1).content());
    }

    @Test
    void shouldPopulateSessionContextFromTurns() {
        String sid = "10000000-0000-0000-0000-000000000003";
        Instant earliest = Instant.parse("2026-01-01T09:00:00Z");
        Instant later = Instant.parse("2026-01-01T09:05:00Z");

        ConversationTurnEntity turn1 = createTurn(sid, "user", "First", earliest);
        ConversationTurnEntity turn2 = createTurn(sid, "assistant", "Reply", later);

        MemorySnapshot snapshot = assembler.assemble(sid, List.of(turn1, turn2));

        SessionContext ctx = snapshot.sessionContext();
        assertNotNull(ctx);
        assertEquals(sid, ctx.sessionId());
        assertEquals(earliest, ctx.sessionStartedAt(), "sessionStartedAt should be the earliest turn timestamp");
        assertEquals(2, ctx.turnCount());
    }

    @Test
    void shouldLeaveUserIdAndTenantIdNullForNow() {
        String sid = "10000000-0000-0000-0000-000000000004";
        ConversationTurnEntity turn = createTurn(sid, "user", "Test", Instant.now());
        MemorySnapshot snapshot = assembler.assemble(sid, List.of(turn));

        SessionContext ctx = snapshot.sessionContext();
        assertNull(ctx.userId(), "userId should be null until session management is wired");
        assertNull(ctx.tenantId(), "tenantId should be null until session management is wired");
    }

    // ── Helper ──

    private ConversationTurnEntity createTurn(String sessionId, String role, String content, Instant createdAt) {
        ConversationTurnEntity entity = new ConversationTurnEntity();
        entity.setTenantId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        entity.setSessionId(UUID.fromString(sessionId));
        entity.setRole(role);
        entity.setContent(content);
        entity.setCreatedAt(createdAt);
        return entity;
    }
}
