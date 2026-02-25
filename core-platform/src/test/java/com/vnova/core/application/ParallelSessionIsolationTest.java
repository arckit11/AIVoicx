package com.vnova.core.application;

import com.vnova.contracts.action.ActionType;
import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.conversation.ConversationResponse;
import com.vnova.contracts.execution.ExecutionResponse;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that session memory is isolated per sessionId so parallel
 * conversations
 * do not interfere or leak data.
 */
class ParallelSessionIsolationTest {

    private ConversationOrchestrator orchestrator;
    private MemoryServiceImpl memoryService;

    @BeforeEach
    void setUp() {
        var conversationRepo = new InMemoryConversationRepository();
        var sessionRepo = new InMemorySessionRepository();
        var memoryRepo = new InMemoryMemoryRepository();
        var assembler = new MemoryAssembler();
        var strategy = new SlidingWindowStrategy();
        int maxTurns = 20;

        memoryService = new MemoryServiceImpl(conversationRepo, sessionRepo, memoryRepo,
                assembler, strategy, maxTurns);

        // Simple mock AI: returns a message containing the sessionId to verify
        // isolation
        AiClient aiClient = (request, memory) -> {
            String sid = request.sessionId();
            return new AiResponse(
                    "Response for " + sid,
                    ActionType.UNKNOWN,
                    Map.of(),
                    Map.of(),
                    List.of(),
                    1.0);
        };

        // Execution not needed for this isolation test
        ExecutionClient executionClient = (req) -> ExecutionResponse.failure("Not used");

        orchestrator = new ConversationOrchestrator(
                memoryService, aiClient, executionClient, new RequestValidator());
    }

    @Test
    void shouldMaintainStrictIsolationAcrossParallelSessions() throws Exception {
        int threadCount = 10;
        int turnsPerSession = 5;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        List<Future<?>> futures = new ArrayList<>();

        // Start 10 parallel conversations
        for (int i = 0; i < threadCount; i++) {
            final String sessionId = "session-" + i;
            final String tenantId = "tenant-" + i;

            futures.add(executor.submit(() -> {
                for (int t = 0; t < turnsPerSession; t++) {
                    String msg = "Message " + t + " for " + sessionId;
                    ConversationResponse response = orchestrator.handle(
                            new ConversationRequest(sessionId, tenantId, msg, Map.of("turn", t)));

                    assertTrue(response.success());
                    assertTrue(response.assistantMessage().contains(sessionId));
                }
            }));
        }

        // Wait for all to finish
        for (Future<?> f : futures) {
            f.get(10, TimeUnit.SECONDS);
        }
        executor.shutdown();

        // Cross-verify isolation for each session
        for (int i = 0; i < threadCount; i++) {
            String sessionId = "session-" + i;
            MemorySnapshot snapshot = memoryService.loadSnapshot(sessionId);

            // 1. Session Context Isolation
            assertEquals(sessionId, snapshot.sessionContext().sessionId());
            assertEquals("tenant-" + i, snapshot.sessionContext().tenantId());
            assertEquals(turnsPerSession * 2, snapshot.sessionContext().turnCount(),
                    "Each turn has 2 messages (user + assistant)");

            // 2. History Isolation
            assertEquals(turnsPerSession * 2, snapshot.recentTurns().size());
            for (var turn : snapshot.recentTurns()) {
                assertTrue(turn.content().contains(sessionId),
                        "Turn content should only contain its own sessionId");
                assertFalse(turn.content().contains("session-" + ((i + 1) % threadCount)),
                        "Data leakage detected! Turn contains content from another session.");
            }
        }
    }
}
