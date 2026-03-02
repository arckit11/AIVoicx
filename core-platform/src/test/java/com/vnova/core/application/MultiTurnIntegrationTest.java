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

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;

/**
 * Integration test simulating a sequential multi-turn conversation.
 */
class MultiTurnIntegrationTest {

        private ConversationOrchestrator orchestrator;
        private MemoryServiceImpl memoryService;

        private static final String TENANT_1 = UUID.randomUUID().toString();
        private static final String TENANT_ACME = UUID.randomUUID().toString();
        private static final String SESSION_1 = UUID.randomUUID().toString();
        private static final String SESSION_2 = UUID.randomUUID().toString();
        private static final String SESSION_3 = UUID.randomUUID().toString();

        /** Tracks the memory snapshot passed to the AI for each call. */
        private MemorySnapshot lastMemorySeenByAi;

        @BeforeEach
        void setUp() {
                var conversationRepo = new InMemoryConversationRepository();
                var sessionRepo = new InMemorySessionRepository();
                var memoryRepo = new InMemoryMemoryRepository();
                var assembler = new MemoryAssembler();
                var strategy = new SlidingWindowStrategy();
                int maxTurns = 20;

                com.vnova.core.memory.guard.MemoryAccessValidator accessValidator = org.mockito.Mockito
                                .mock(com.vnova.core.memory.guard.MemoryAccessValidator.class);
                com.vnova.core.memory.repository.UserMemoryRepository userMemoryRepository = org.mockito.Mockito
                                .mock(com.vnova.core.memory.repository.UserMemoryRepository.class);
                org.mockito.Mockito.when(userMemoryRepository.save(org.mockito.ArgumentMatchers.any()))
                                .thenAnswer(invocation -> reactor.core.publisher.Mono.just(invocation.getArgument(0)));
                com.vnova.core.memory.policy.ContextPruningTrigger pruningTrigger = org.mockito.Mockito
                                .mock(com.vnova.core.memory.policy.ContextPruningTrigger.class);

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

                com.vnova.core.memory.guard.ProtectedContextValidator protectedContextValidator = new com.vnova.core.memory.guard.ProtectedContextValidator(
                                new com.vnova.core.memory.policy.ProtectedContextKeys(
                                                new com.vnova.core.memory.policy.ProtectedContextProperties()));

                memoryService = new MemoryServiceImpl(accessValidator, conversationRepo, sessionRepo, memoryRepo,
                                userMemoryRepository, sessionMemoryService, assembler, strategy, pruningTrigger,
                                protectedContextValidator, maxTurns);

                AiClient aiClient = (request, memory) -> {
                        lastMemorySeenByAi = memory;

                        if (request.userMessage().contains("shoes")) {
                                return Mono.just(new AiResponse(
                                                "I found some shoes for you!",
                                                ActionType.SEARCH_PRODUCT,
                                                Map.of("query", "shoes"),
                                                Map.of(),
                                                Map.of(),
                                                List.of("Would you like to add any to your cart?"),
                                                0.95));
                        } else {
                                return Mono.just(new AiResponse(
                                                "Added to your cart!",
                                                ActionType.ADD_TO_CART,
                                                ActionType.SEARCH_PRODUCT != null ? Map.of("productId", "shoe-42")
                                                                : Map.of(),
                                                Map.of(),
                                                Map.of(),
                                                List.of(),
                                                0.90));
                        }
                };

                ExecutionClient executionClient = (execReq) -> {
                        if (execReq.actionType() == ActionType.SEARCH_PRODUCT) {
                                return Mono.just(ExecutionResponse.success("Found products", Map.of(
                                                "currentProductId", "shoe-42",
                                                "resultCount", 5)));
                        } else if (execReq.actionType() == ActionType.ADD_TO_CART) {
                                return Mono.just(ExecutionResponse.success("Added to cart", Map.of(
                                                "cartItemId", "cart-item-1",
                                                "productId", "shoe-42")));
                        }
                        return Mono.just(ExecutionResponse.failure("Unknown action"));
                };

                orchestrator = new ConversationOrchestrator(
                                memoryService, aiClient, executionClient, new RequestValidator());
        }

        @Test
        void shouldPreserveProductIdAcrossConversationTurns() {
                String sessionId = SESSION_1;

                // ── Turn 1: "Find shoes" ──
                ConversationRequest turn1 = new ConversationRequest(
                                sessionId, "Find shoes", Map.of());

                ConversationResponse response1 = withTenant(TENANT_1, orchestrator.handle(turn1)).block();

                assertNotNull(response1);
                assertTrue(response1.success(), "Turn 1 should succeed");
                assertTrue(response1.assistantMessage().contains("shoes"),
                                "Turn 1 response should mention shoes");

                // Verify execution result was fed back into memory
                MemorySnapshot snapshotAfterTurn1 = withTenant(TENANT_1, memoryService.loadSnapshot(sessionId))
                                .block();
                assertNotNull(snapshotAfterTurn1);
                assertEquals("shoe-42", snapshotAfterTurn1.contextMetadata().get("currentProductId"),
                                "Product ID from execution should be in context after Turn 1");
                assertEquals(5, snapshotAfterTurn1.contextMetadata().get("resultCount"),
                                "Result count should also be in context");

                // ── Turn 2: "Add to cart" ──
                ConversationRequest turn2 = new ConversationRequest(
                                sessionId, "Add to cart", Map.of());

                ConversationResponse response2 = withTenant(TENANT_1, orchestrator.handle(turn2)).block();

                assertNotNull(response2);
                assertTrue(response2.success(), "Turn 2 should succeed");
                assertTrue(response2.assistantMessage().contains("cart"),
                                "Turn 2 response should mention cart");

                // Verify the AI saw the product ID from Turn 1 in its memory context
                assertNotNull(lastMemorySeenByAi, "AI should have received memory");
                assertEquals("shoe-42", lastMemorySeenByAi.contextMetadata().get("currentProductId"),
                                "AI should see Turn 1's product ID in context during Turn 2");

                // Verify conversation history is also available
                assertFalse(lastMemorySeenByAi.recentTurns().isEmpty(),
                                "AI should see conversation history from Turn 1");
        }

        @Test
        void shouldMaintainSessionContextAcrossTurns() {
                String sessionId = SESSION_2;

                // Turn 1
                withTenant(TENANT_ACME, orchestrator.handle(new ConversationRequest(
                                sessionId, "Find shoes", Map.of()))).block();

                // Turn 2
                withTenant(TENANT_ACME, orchestrator.handle(new ConversationRequest(
                                sessionId, "Add to cart", Map.of()))).block();

                // Verify session context accumulated correctly
                MemorySnapshot snapshot = withTenant(TENANT_ACME, memoryService.loadSnapshot(sessionId)).block();

                assertNotNull(snapshot);
                assertNotNull(snapshot.sessionContext(), "Session context should be populated");
                assertEquals(sessionId, snapshot.sessionContext().sessionId());
                assertEquals(TENANT_ACME, snapshot.sessionContext().tenantId());
                assertEquals(4, snapshot.sessionContext().turnCount(),
                                "Turn count should be 4 after two conversations (2 turns each: user + assistant)");
        }

        @Test
        void shouldPreserveEarlierContextWhenNewExecutionAddsMore() {
                String sessionId = SESSION_3;

                // Turn 1: "Find shoes"
                withTenant(TENANT_1, orchestrator.handle(new ConversationRequest(
                                sessionId, "Find shoes", Map.of()))).block();

                // Turn 2: "Add to cart"
                withTenant(TENANT_1, orchestrator.handle(new ConversationRequest(
                                sessionId, "Add to cart", Map.of()))).block();

                // Both execution results should be merged in context
                MemorySnapshot snapshot = withTenant(TENANT_1, memoryService.loadSnapshot(sessionId)).block();

                assertNotNull(snapshot);
                assertEquals("shoe-42", snapshot.contextMetadata().get("currentProductId"),
                                "Product ID from Turn 1 should still be present");
                assertEquals("cart-item-1", snapshot.contextMetadata().get("cartItemId"),
                                "Cart item from Turn 2 should be merged in");
        }

        private <T> Mono<T> withTenant(String tenantId, Mono<T> publisher) {
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                tenantId, null, java.util.List.of());
                return publisher.contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
        }
}
