package com.vnova.core.memory.service;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.InMemoryConversationRepository;
import com.vnova.core.memory.repository.MemoryRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.repository.UserMemoryRepository;
import com.vnova.core.memory.strategy.ContextTruncationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import com.vnova.contracts.memory.MemorySnapshot;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class MemoryServiceImplTest {

    private MemoryServiceImpl memoryService;
    private InMemoryConversationRepository conversationRepository;
    private SessionRepository sessionRepository;
    private MemoryRepository memoryRepository;
    private UserMemoryRepository userMemoryRepository;
    private MemoryAssembler memoryAssembler;
    private ContextTruncationStrategy truncationStrategy;

    @BeforeEach
    void setUp() {
        conversationRepository = new InMemoryConversationRepository();
        sessionRepository = mock(SessionRepository.class);
        memoryRepository = mock(MemoryRepository.class);
        userMemoryRepository = mock(UserMemoryRepository.class);
        memoryAssembler = mock(MemoryAssembler.class);
        truncationStrategy = mock(ContextTruncationStrategy.class);

        memoryService = new MemoryServiceImpl(
                conversationRepository,
                sessionRepository,
                memoryRepository,
                userMemoryRepository,
                memoryAssembler,
                truncationStrategy,
                10);
    }

    @Test
    void saveTurn_shouldAssignSequentialTurnNumbers() {
        String sessionId = "s1";

        // Mock session repository to return a session
        when(sessionRepository.findBySessionId(sessionId)).thenReturn(Optional.of(new SessionEntity()));

        // Act: Save first turn
        memoryService.saveTurn(sessionId, "Hello", "Hi there");

        // Assert: 2 turns saved (user + assistant)
        List<ConversationTurnEntity> turns = conversationRepository.findBySessionIdOrderByTurnNumberAsc(sessionId);
        assertEquals(2, turns.size());
        assertEquals(1, turns.get(0).getTurnNumber());
        assertEquals(2, turns.get(1).getTurnNumber());

        // Act: Save second turn
        memoryService.saveTurn(sessionId, "How are you?", "I am good");

        // Assert: 4 turns total, sequential numbers
        turns = conversationRepository.findBySessionIdOrderByTurnNumberAsc(sessionId);
        assertEquals(4, turns.size());
        assertEquals(3, turns.get(2).getTurnNumber());
        assertEquals(4, turns.get(3).getTurnNumber());
    }

    @Test
    void saveTurn_shouldHandleCollisionTimestamps() {
        // This test is implicitly handled by using sequential integers instead of just
        // timestamps
        String sessionId = "collision-session";
        when(sessionRepository.findBySessionId(sessionId)).thenReturn(Optional.of(new SessionEntity()));

        memoryService.saveTurn(sessionId, "T1", "R1");
        memoryService.saveTurn(sessionId, "T2", "R2");
        memoryService.saveTurn(sessionId, "T3", "R3");

        List<ConversationTurnEntity> turns = conversationRepository.findBySessionIdOrderByTurnNumberAsc(sessionId);
        assertEquals(6, turns.size());
        for (int i = 0; i < 6; i++) {
            assertEquals(i + 1, turns.get(i).getTurnNumber());
        }
    }

    @Test
    void loadSnapshot_shouldRetrieveTurnsInCorrectOrder() {
        String sessionId = "s-history";

        // Save turns manually in repo (avoiding saveTurn service logic to isolate
        // loadSnapshot)
        ConversationTurnEntity t2 = new ConversationTurnEntity();
        t2.setSessionId(sessionId);
        t2.setTurnNumber(2);
        t2.setContent("Turn 2");

        ConversationTurnEntity t1 = new ConversationTurnEntity();
        t1.setSessionId(sessionId);
        t1.setTurnNumber(1);
        t1.setContent("Turn 1");

        conversationRepository.save(t1);
        conversationRepository.save(t2);

        // Mock memory repository for loadPersistedContext
        when(memoryRepository.findTopBySessionIdOrderByCreatedAtDesc(anyString())).thenReturn(Optional.empty());

        // Mock assembler (4-arg version)
        MemorySnapshot mockSnapshot = mock(MemorySnapshot.class);
        when(memoryAssembler.assemble(eq(sessionId), anyList(), any(), anyMap(), anyMap())).thenReturn(mockSnapshot);
        when(memoryAssembler.assemble(eq(sessionId), anyList(), any(), anyMap())).thenReturn(mockSnapshot);

        // Mock truncation strategy
        when(truncationStrategy.truncate(any(), anyInt())).thenReturn(mockSnapshot);

        // Act
        MemorySnapshot result = memoryService.loadSnapshot(sessionId);

        // Assert
        assertEquals(mockSnapshot, result);
        verify(memoryAssembler).assemble(eq(sessionId), argThat(list -> list.size() == 2 &&
                list.get(0).getTurnNumber() == 1 &&
                list.get(1).getTurnNumber() == 2), any(), anyMap(), anyMap());
                list.get(1).getTurnNumber() == 2), any(), anyMap());
    }

    @Test
    void loadSnapshot_shouldReturnEmptySnapshotWhenNoHistory() {
        String sessionId = "empty-session";
        MemorySnapshot mockSnapshot = mock(MemorySnapshot.class);
        when(memoryRepository.findTopBySessionIdOrderByCreatedAtDesc(anyString())).thenReturn(Optional.empty());
        when(memoryAssembler.assemble(eq(sessionId), anyList(), any(), anyMap(), anyMap())).thenReturn(mockSnapshot);
        when(memoryAssembler.assemble(eq(sessionId), anyList(), any(), anyMap())).thenReturn(mockSnapshot);
        when(truncationStrategy.truncate(any(), anyInt())).thenReturn(mockSnapshot);

        MemorySnapshot result = memoryService.loadSnapshot(sessionId);

        assertEquals(mockSnapshot, result);
    }

    @Test
    void loadSnapshot_shouldRetrieveTurnsInChronologicalOrderEvenIfTurnNumbersAreMixed() {
        String sessionId = "chrono-session";

        // Create turns with specific timestamps
        java.time.Instant now = java.time.Instant.now();

        ConversationTurnEntity tLater = new ConversationTurnEntity();
        tLater.setSessionId(sessionId);
        tLater.setTurnNumber(10); // Higher turn number
        tLater.setContent("Later context, but saved with high turn number");
        tLater.setCreatedAt(now.plusSeconds(60));

        ConversationTurnEntity tEarlier = new ConversationTurnEntity();
        tEarlier.setSessionId(sessionId);
        tEarlier.setTurnNumber(1); // Lower turn number
        tEarlier.setContent("Earlier context");
        tEarlier.setCreatedAt(now);

        // Save in "wrong" order of turn number to ensure sorting works
        conversationRepository.save(tEarlier);
        conversationRepository.save(tLater);

        when(memoryRepository.findTopBySessionIdOrderByCreatedAtDesc(anyString())).thenReturn(Optional.empty());
        MemorySnapshot mockSnapshot = mock(MemorySnapshot.class);
        when(memoryAssembler.assemble(eq(sessionId), anyList(), any(), anyMap(), anyMap())).thenReturn(mockSnapshot);
        when(truncationStrategy.truncate(any(), anyInt())).thenReturn(mockSnapshot);

        // Act
        memoryService.loadSnapshot(sessionId);

        // Assert: Verify assembler received list ordered by time (tEarlier then tLater)
        verify(memoryAssembler).assemble(eq(sessionId), argThat(list -> list.size() == 2 &&
                list.get(0).getContent().equals("Earlier context") &&
                list.get(1).getContent().equals("Later context, but saved with high turn number")), any(), anyMap(),
                anyMap());
    }
}
