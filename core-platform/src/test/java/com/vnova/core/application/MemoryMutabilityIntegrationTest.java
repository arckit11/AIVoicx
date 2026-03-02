package com.vnova.core.application;

import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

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
                                protectedContextValidator, 20);

                mockAi = new MockAiClient();
                orchestrator = new ConversationOrchestrator(
                                memoryService, mockAi, req -> Mono.empty(), new RequestValidator());
        }

        @Test
        void shouldEvolveStateAcrossMultipleTurns() {
                String sessionId = "00000000-0000-0000-0000-000000000001";
                String tenantId = "00000000-0000-0000-0000-000000000002";

                // Turn 1: Set a preference
                mockAi.setNextContextUpdates(Map.of("pref", "fast"));
                withTenant(tenantId,
                                orchestrator.handle(new ConversationRequest(sessionId, "Set pref to fast", Map.of())))
                                .block();

                MemorySnapshot snap1 = withTenant(tenantId, memoryService.loadSnapshot(sessionId)).block();
                assertNotNull(snap1);
                assertEquals("fast", snap1.contextMetadata().get("pref"));

                // Turn 2: Update the preference
                mockAi.setNextContextUpdates(Map.of("pref", "secure"));
                withTenant(tenantId,
                                orchestrator.handle(
                                                new ConversationRequest(sessionId, "Change pref to secure", Map.of())))
                                .block();

                MemorySnapshot snap2 = withTenant(tenantId, memoryService.loadSnapshot(sessionId)).block();
                assertNotNull(snap2);
                assertEquals("secure", snap2.contextMetadata().get("pref"));

                // Turn 3: Delete the preference (explicitly pass null)
                Map<String, Object> updates = new HashMap<>();
                updates.put("pref", null);
                mockAi.setNextContextUpdates(updates);
                withTenant(tenantId, orchestrator.handle(new ConversationRequest(sessionId, "Delete pref", Map.of())))
                                .block();

                MemorySnapshot snap3 = withTenant(tenantId, memoryService.loadSnapshot(sessionId)).block();
                assertNotNull(snap3);
                assertFalse(snap3.contextMetadata().containsKey("pref"), "Key 'pref' should have been removed");

                // Turn 4: Clear all context
                withTenant(tenantId, memoryService.clearContext(sessionId)).block();
                MemorySnapshot snap4 = withTenant(tenantId, memoryService.loadSnapshot(sessionId)).block();
                assertNotNull(snap4);
                assertTrue(snap4.contextMetadata().isEmpty(), "Context should be completely empty after clear");
        }

        private <T> Mono<T> withTenant(String tenantId, Mono<T> publisher) {
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                tenantId, null, java.util.List.of());
                return publisher.contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
        }

        private static class MockAiClient implements AiClient {
                private Map<String, Object> nextUpdates = Map.of();

                void setNextContextUpdates(Map<String, Object> updates) {
                        this.nextUpdates = updates;
                }

                @Override
                public Mono<AiResponse> reason(ConversationRequest request, MemorySnapshot memory) {
                        return Mono.just(new AiResponse(
                                        "OK",
                                        com.vnova.contracts.action.ActionType.UNKNOWN,
                                        java.util.Map.of(),
                                        java.util.Map.of(),
                                        nextUpdates,
                                        java.util.List.of(),
                                        1.0));
                }
        }
}
