package com.vnova.core.application;

import com.vnova.contracts.action.ActionType;
import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.entity.UserMemoryEntity;
import com.vnova.core.memory.repository.InMemoryConversationRepository;
import com.vnova.core.memory.repository.InMemoryMemoryRepository;
import com.vnova.core.memory.repository.InMemorySessionRepository;
import com.vnova.core.memory.repository.UserMemoryRepository;
import com.vnova.core.memory.service.MemoryAssembler;
import com.vnova.core.memory.service.MemoryServiceImpl;
import com.vnova.core.memory.service.SessionMemoryService;
import com.vnova.core.memory.strategy.SlidingWindowStrategy;
import com.vnova.core.validation.RequestValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Verifies that user-level preferences are persisted and restored across
 * sessions.
 */
class UserMemoryPersistenceIntegrationTest {

        private ConversationOrchestrator orchestrator;
        private MemoryServiceImpl memoryService;
        private UserMemoryRepository userMemoryRepository;
        private InMemorySessionRepository sessionRepository;

        private AiResponse nextAiResponse;

        @BeforeEach
        void setUp() {
                var conversationRepo = new InMemoryConversationRepository();
                sessionRepository = new InMemorySessionRepository();
                var memoryRepo = new InMemoryMemoryRepository();
                userMemoryRepository = mock(UserMemoryRepository.class);
                var assembler = new MemoryAssembler();
                var strategy = new SlidingWindowStrategy();

                com.vnova.core.memory.guard.MemoryAccessValidator accessValidator = mock(
                                com.vnova.core.memory.guard.MemoryAccessValidator.class);
                com.vnova.core.memory.policy.ContextPruningTrigger pruningTrigger = mock(
                                com.vnova.core.memory.policy.ContextPruningTrigger.class);
                when(pruningTrigger.evaluateAndPrune(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));

                var sessionMemoryService = mock(SessionMemoryService.class);
                when(sessionMemoryService.getSession(anyString())).thenReturn(Mono.just("{\"tenantId\":\"tenant-1\"}"));
                when(sessionMemoryService.createSession(anyString(), anyString())).thenReturn(Mono.just(true));
                when(sessionMemoryService.refreshTtl(anyString())).thenReturn(Mono.just(true));

                com.vnova.core.memory.guard.ProtectedContextValidator protectedContextValidator = new com.vnova.core.memory.guard.ProtectedContextValidator(
                                new com.vnova.core.memory.policy.ProtectedContextKeys(
                                                new com.vnova.core.memory.policy.ProtectedContextProperties()));

                memoryService = new MemoryServiceImpl(accessValidator, conversationRepo, sessionRepository, memoryRepo,
                                userMemoryRepository, sessionMemoryService, assembler, strategy, pruningTrigger,
                                protectedContextValidator, 20);

                AiClient aiClient = (request, memory) -> Mono.just(nextAiResponse);

                ExecutionClient executionClient = (execReq) -> Mono.just(ExecutionResponse.success("Ok", Map.of()));

                orchestrator = new ConversationOrchestrator(
                                memoryService, aiClient, executionClient, new RequestValidator());
        }

        @Test
        void shouldPersistAndRestoreUserPreferencesAcrossSessions() {
                String sessionId1 = "session-1";
                String userId = "user-123";
                String tenantId = "tenant-1";

                // Setup session with userId
                SessionEntity session1 = new SessionEntity();
                session1.setId(UUID.fromString(sessionId1));
                session1.setTenantId(UUID.fromString(tenantId));
                session1.setUserId(UUID.fromString(userId));
                sessionRepository.save(session1).block();

                // ── Step 1: User states preference ──
                nextAiResponse = new AiResponse(
                                "Got it, you're vegan!",
                                ActionType.UNKNOWN,
                                Map.of(),
                                Map.of(),
                                Map.of("diet", "vegan"),
                                List.of(),
                                1.0);

                when(userMemoryRepository.findById(UUID.fromString(userId))).thenReturn(Mono.empty());
                when(userMemoryRepository.save(any())).thenReturn(Mono.just(new UserMemoryEntity()));

                ConversationRequest request1 = new ConversationRequest(sessionId1, "I am vegan", Map.of());
                withTenant(tenantId, orchestrator.handle(request1)).block();

                // Verify it was saved
                ArgumentCaptor<UserMemoryEntity> captor = ArgumentCaptor.forClass(UserMemoryEntity.class);
                verify(userMemoryRepository).save(captor.capture());
                assertTrue(captor.getValue().getMemoryData().contains("\"diet\":\"vegan\""));

                // ── Step 2: New session, same user ──
                String sessionId2 = "session-2";
                SessionEntity session2 = new SessionEntity();
                session2.setId(UUID.fromString(sessionId2));
                session2.setTenantId(UUID.fromString(tenantId));
                session2.setUserId(UUID.fromString(userId));
                sessionRepository.save(session2).block();

                // Mock background memory load
                UserMemoryEntity storedMemory = new UserMemoryEntity();
                storedMemory.setUserId(UUID.fromString(userId));
                storedMemory.setMemoryData("{\"diet\":\"vegan\"}");
                when(userMemoryRepository.findById(UUID.fromString(userId))).thenReturn(Mono.just(storedMemory));

                // Load snapshot for the new session
                MemorySnapshot snapshot = withTenant(tenantId, memoryService.loadSnapshot(sessionId2)).block();

                // Verify the preference is restored
                assertNotNull(snapshot);
                assertEquals("vegan", snapshot.userMetadata().get("diet"),
                                "User metadata should be restored from long-term memory in the new session");
        }

        private <T> Mono<T> withTenant(String tenantId, Mono<T> publisher) {
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                tenantId, null, java.util.List.of());
                return publisher.contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
        }
}
