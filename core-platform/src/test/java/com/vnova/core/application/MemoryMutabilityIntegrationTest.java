package com.vnova.core.application;

import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.memory.repository.InMemoryConversationRepository;
import com.vnova.core.memory.repository.InMemoryMemoryRepository;
import com.vnova.core.memory.repository.InMemorySessionRepository;
import com.vnova.core.memory.service.MemoryAssembler;
import com.vnova.core.memory.service.MemoryServiceImpl;
import com.vnova.core.memory.strategy.SlidingWindowStrategy;
import com.vnova.core.validation.RequestValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that session memory state can evolve across turns:
 * 1. Set a value
 * 2. Update a value
 * 3. Delete a value (via null)
 */
class MemoryMutabilityIntegrationTest {

    private ConversationOrchestrator orchestrator;
    private MemoryServiceImpl memoryService;
    private MockAiClient mockAi;

    @BeforeEach
    void setUp() {
        var conversationRepo = new InMemoryConversationRepository();
        var sessionRepo = new InMemorySessionRepository();
        var memoryRepo = new InMemoryMemoryRepository();
        var assembler = new MemoryAssembler();
        var strategy = new SlidingWindowStrategy();

        memoryService = new MemoryServiceImpl(conversationRepo, sessionRepo, memoryRepo,
                assembler, strategy, 20);

        mockAi = new MockAiClient();
        orchestrator = new ConversationOrchestrator(
                memoryService, mockAi, req -> null, new RequestValidator());
    }

    @Test
    void shouldEvolveStateAcrossMultipleTurns() {
        String sessionId = "mutability-session";
        String tenantId = "test-tenant";

        // Turn 1: Set a preference
        mockAi.setNextContextUpdates(Map.of("pref", "fast"));
        orchestrator.handle(new ConversationRequest(sessionId, tenantId, "Set pref to fast", Map.of()));

        MemorySnapshot snap1 = memoryService.loadSnapshot(sessionId);
        assertEquals("fast", snap1.contextMetadata().get("pref"));

        // Turn 2: Update the preference
        mockAi.setNextContextUpdates(Map.of("pref", "secure"));
        orchestrator.handle(new ConversationRequest(sessionId, tenantId, "Change pref to secure", Map.of()));

        MemorySnapshot snap2 = memoryService.loadSnapshot(sessionId);
        assertEquals("secure", snap2.contextMetadata().get("pref"));

        // Turn 3: Delete the preference (explicitly pass null)
        Map<String, Object> updates = new HashMap<>();
        updates.put("pref", null);
        mockAi.setNextContextUpdates(updates);
        orchestrator.handle(new ConversationRequest(sessionId, tenantId, "Delete pref", Map.of()));

        MemorySnapshot snap3 = memoryService.loadSnapshot(sessionId);
        assertFalse(snap3.contextMetadata().containsKey("pref"), "Key 'pref' should have been removed");

        // Turn 4: Clear all context
        memoryService.clearContext(sessionId);
        MemorySnapshot snap4 = memoryService.loadSnapshot(sessionId);
        assertTrue(snap4.contextMetadata().isEmpty(), "Context should be completely empty after clear");
    }

    private static class MockAiClient implements AiClient {
        private Map<String, Object> nextUpdates = Map.of();

        void setNextContextUpdates(Map<String, Object> updates) {
            this.nextUpdates = updates;
        }

        @Override
        public AiResponse reason(ConversationRequest request, MemorySnapshot memory) {
            return new AiResponse(
                    "OK",
                    null,
                    Map.of(),
                    nextUpdates,
                    List.of(),
                    1.0);
        }
    }
}
