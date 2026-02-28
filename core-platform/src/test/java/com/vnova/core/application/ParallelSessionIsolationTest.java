package com.vnova.core.application;

import com.vnova.contracts.action.ActionType;
import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.conversation.ConversationResponse;
import com.vnova.contracts.execution.ExecutionResponse;
import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.memory.guard.MemoryAccessValidator;
import com.vnova.core.memory.repository.InMemoryConversationRepository;
import com.vnova.core.memory.repository.InMemoryMemoryRepository;
import com.vnova.core.memory.repository.InMemorySessionRepository;
import com.vnova.core.memory.service.MemoryAssembler;
import com.vnova.core.memory.service.MemoryServiceImpl;
import com.vnova.core.memory.strategy.SlidingWindowStrategy;
import com.vnova.core.validation.RequestValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that session memory is isolated per sessionId so parallel
 * conversations do not interfere or leak data.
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

                var sessionMemoryService = org.mockito.Mockito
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
                com.vnova.core.memory.policy.ContextPruningTrigger pruningTrigger = org.mockito.Mockito
                                .mock(com.vnova.core.memory.policy.ContextPruningTrigger.class);

                com.vnova.core.memory.guard.ProtectedContextValidator protectedContextValidator = new com.vnova.core.memory.guard.ProtectedContextValidator(
                                new com.vnova.core.memory.policy.ProtectedContextKeys(
                                                new com.vnova.core.memory.policy.ProtectedContextProperties()));

                memoryService = new MemoryServiceImpl(accessValidator, conversationRepo, sessionRepo, memoryRepo,
                                userMemoryRepository, sessionMemoryService, assembler, strategy, pruningTrigger,
                                protectedContextValidator, maxTurns);

                AiClient aiClient = (request, memory) -> {
                        String sid = request.sessionId();
                        return Mono.just(new AiResponse(
                                        "Response for " + sid,
                                        com.vnova.contracts.action.ActionType.UNKNOWN,
                                        java.util.Collections.<String, Object>emptyMap(),
                                        java.util.Collections.<String, Object>emptyMap(),
                                        java.util.Collections.<String, Object>emptyMap(),
                                        java.util.Collections.<String>emptyList(),
                                        1.0));
                };

                ExecutionClient executionClient = (req) -> Mono.just(ExecutionResponse.failure("Not used"));

                orchestrator = new ConversationOrchestrator(
                                memoryService, aiClient, executionClient, new RequestValidator());
        }

        @Test
        void shouldMaintainStrictIsolationAcrossParallelSessions() throws Exception {
                int threadCount = 10;
                int turnsPerSession = 5;
                ExecutorService executor = Executors.newFixedThreadPool(threadCount);
                List<Future<?>> futures = new ArrayList<>();

                for (int i = 0; i < threadCount; i++) {
                        final String sessionId = "session-" + i;
                        final String tenantId = "tenant-" + i;

                        futures.add(executor.submit(() -> {
                                for (int t = 0; t < turnsPerSession; t++) {
                                        String msg = "Message " + t + " for " + sessionId;
                                        ConversationResponse response = withTenant(tenantId, orchestrator.handle(
                                                        new ConversationRequest(sessionId, msg, Map.of("turn", t))))
                                                        .block();

                                        assertNotNull(response);
                                        assertTrue(response.success());
                                        assertTrue(response.assistantMessage().contains(sessionId));
                                }
                        }));
                }

                for (Future<?> f : futures) {
                        f.get(20, TimeUnit.SECONDS);
                }
                executor.shutdown();

                for (int i = 0; i < threadCount; i++) {
                        String sessionId = "session-" + i;
                        String tenantId = "tenant-" + i;
                        MemorySnapshot snapshot = withTenant(tenantId, memoryService.loadSnapshot(sessionId)).block();
                        assertNotNull(snapshot);

                        assertEquals(sessionId, snapshot.sessionContext().sessionId());
                        assertEquals("tenant-" + i, snapshot.sessionContext().tenantId());
                        assertEquals(turnsPerSession * 2, snapshot.sessionContext().turnCount());

                        assertEquals(turnsPerSession * 2, snapshot.recentTurns().size());
                        for (var turn : snapshot.recentTurns()) {
                                assertTrue(turn.content().contains(sessionId));
                                assertFalse(turn.content().contains("session-" + ((i + 1) % threadCount)));
                        }
                }
        }

        private <T> Mono<T> withTenant(String tenantId, Mono<T> publisher) {
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                tenantId, null, java.util.List.of());
                return publisher.contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
        }
}
