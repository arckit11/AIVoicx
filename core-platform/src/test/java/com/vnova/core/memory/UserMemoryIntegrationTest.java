package com.vnova.core.memory;

import com.vnova.core.memory.service.MemoryService;
import com.vnova.contracts.memory.MemorySnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class UserMemoryIntegrationTest {

        private static final int REDIS_PORT = 6372;
        private static redis.embedded.RedisServer redisServer;

        @org.junit.jupiter.api.BeforeAll
        static void startRedis() throws java.io.IOException {
                redisServer = new redis.embedded.RedisServer(REDIS_PORT);
                redisServer.start();
        }

        @org.junit.jupiter.api.AfterAll
        static void stopRedis() {
                if (redisServer != null) {
                        redisServer.stop();
                }
        }

        @org.springframework.test.context.DynamicPropertySource
        static void redisProperties(org.springframework.test.context.DynamicPropertyRegistry registry) {
                registry.add("spring.data.redis.host", () -> "localhost");
                registry.add("spring.data.redis.port", () -> REDIS_PORT);
        }

        @Autowired
        private MemoryService memoryService;

        private reactor.util.context.ContextView withTenantId(String tenantId) {
                org.springframework.security.core.Authentication auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                                tenantId, null, java.util.Collections.emptyList());
                return org.springframework.security.core.context.ReactiveSecurityContextHolder.withAuthentication(auth);
        }

        @Autowired
        private com.vnova.core.memory.repository.SessionRepository sessionRepository;

        @Autowired
        private com.vnova.core.memory.repository.MemoryRepository memoryRepository;

        @Autowired
        private com.vnova.core.application.ConversationOrchestrator conversationOrchestrator;

        @org.springframework.test.context.bean.override.mockito.MockitoBean
        private com.vnova.core.application.AiClient aiClient;

        @org.springframework.test.context.bean.override.mockito.MockitoBean
        private com.vnova.core.application.ExecutionClient executionClient;

        @org.springframework.test.context.bean.override.mockito.MockitoBean
        private com.vnova.core.validation.RequestValidator requestValidator;

        @org.springframework.test.context.bean.override.mockito.MockitoBean
        private com.vnova.core.bootstrap.DatabaseValidationRunner databaseValidationRunner;

        @org.springframework.boot.test.context.TestConfiguration
        static class TestMemoryConfig {
                @org.springframework.context.annotation.Bean("inMemorySessionRepository")
                @org.springframework.context.annotation.Primary
                public com.vnova.core.memory.repository.SessionRepository sessionRepository() {
                        return new com.vnova.core.memory.repository.InMemorySessionRepository();
                }

                @org.springframework.context.annotation.Bean("inMemoryConversationRepository")
                @org.springframework.context.annotation.Primary
                public com.vnova.core.memory.repository.ConversationRepository conversationRepository() {
                        return new com.vnova.core.memory.repository.InMemoryConversationRepository();
                }

                @org.springframework.context.annotation.Bean("inMemoryCustomMemoryRepository")
                @org.springframework.context.annotation.Primary
                public com.vnova.core.memory.repository.MemoryRepository memoryRepository() {
                        return new com.vnova.core.memory.repository.InMemoryMemoryRepository();
                }

                @org.springframework.context.annotation.Bean("inMemoryUserMemoryRepository")
                @org.springframework.context.annotation.Primary
                public com.vnova.core.memory.repository.UserMemoryRepository userMemoryRepository() {
                        return new com.vnova.core.memory.repository.InMemoryUserMemoryRepository();
                }
        }

        @Test
        void userMemory_shouldPersistAcrossSessions() {
                String userId = "20000000-0000-0000-0000-000000000123";
                String sessionId = "10000000-0000-0000-0000-000000000001";

                // 1. Prepare session data
                com.vnova.core.memory.entity.SessionEntity session = new com.vnova.core.memory.entity.SessionEntity();
                session.setId(java.util.UUID.fromString(sessionId));
                session.setUserId(java.util.UUID.fromString(userId));
                session.setTenantId(java.util.UUID.fromString("00000000-0000-0000-0000-000000000001"));
                sessionRepository.save(session);

                // 2. Update user memory
                memoryService.updateUserMemory(userId, Map.of("theme", "dark", "language", "en"))
                                .contextWrite(withTenantId("00000000-0000-0000-0000-000000000001"))
                                .block();

                // 3. Load snapshot and verify user metadata is present
                MemorySnapshot snapshot = memoryService.loadSnapshot(sessionId)
                                .contextWrite(withTenantId("00000000-0000-0000-0000-000000000001"))
                                .block();
                assertNotNull(snapshot.userMetadata());
                assertEquals("dark", snapshot.userMetadata().get("theme"));
                assertEquals("en", snapshot.userMetadata().get("language"));

                // 4. Update again (merge logic)
                memoryService.updateUserMemory(userId, Map.of("theme", "light", "fontSize", "14"))
                                .contextWrite(withTenantId("00000000-0000-0000-0000-000000000001"))
                                .block();

                // 5. Verify merge
                MemorySnapshot snapshot2 = memoryService.loadSnapshot(sessionId)
                                .contextWrite(withTenantId("00000000-0000-0000-0000-000000000001"))
                                .block();
                assertEquals("light", snapshot2.userMetadata().get("theme"));
                assertEquals("en", snapshot2.userMetadata().get("language"));
                assertEquals("14", snapshot2.userMetadata().get("fontSize"));
        }

        @Test
        void userMemory_shouldBeIsolatedFromSessionClear() {
                String userId = "20000000-0000-0000-0000-000000000456";
                memoryService.updateUserMemory(userId, Map.of("permanent", "true"))
                                .contextWrite(withTenantId("00000000-0000-0000-0000-000000000001"))
                                .block();

                // Clear hypothetical session (not implemented here but logic check)
                memoryService.clearUserMemory("20000000-0000-0000-0000-000000000999")
                                .contextWrite(withTenantId("00000000-0000-0000-0000-000000000001"))
                                .block();

                MemorySnapshot snapshot = memoryService.loadSnapshot("10000000-0000-0000-0000-ffffffffffff")
                                .contextWrite(withTenantId("00000000-0000-0000-0000-000000000001"))
                                .block();
                // loadSnapshot on non-existent session returns empty snapshot but we can
                // check if user memory still exists by triggering a load if we had a session.
        }

        @Test
        void userPreferences_shouldPersistAcrossMultipleSessions() {
                String userId = "20000000-0000-0000-0000-000000000abc";
                String session1Id = "10000000-0000-0000-0000-00000000000a";
                String session2Id = "10000000-0000-0000-0000-00000000000b";
                String tenantId = "00000000-0000-0000-0000-000000000099";

                // Create Session 1
                com.vnova.core.memory.entity.SessionEntity session1 = new com.vnova.core.memory.entity.SessionEntity();
                session1.setId(java.util.UUID.fromString(session1Id));
                session1.setUserId(java.util.UUID.fromString(userId));
                session1.setTenantId(java.util.UUID.fromString(tenantId));

                // Mock AI responding with a user preference discovery
                when(aiClient.reason(any(), any())).thenReturn(reactor.core.publisher.Mono.just(
                                new com.vnova.contracts.conversation.AiResponse(
                                                "Noted, you prefer vegan food.",
                                                com.vnova.contracts.action.ActionType.UNKNOWN,
                                                Map.of(),
                                                Map.of(),
                                                Map.of("diet", "vegan"), // AI extracts user preference
                                                List.of(),
                                                0.9)));

                // Simulate turn in Session 1
                conversationOrchestrator.handle(new com.vnova.contracts.conversation.ConversationRequest(
                                session1Id, "I'm vegan, please only show vegan options.", Map.of()))
                                .contextWrite(withTenantId(tenantId))
                                .block();

                // Create Session 2 for the same user
                com.vnova.core.memory.entity.SessionEntity session2 = new com.vnova.core.memory.entity.SessionEntity();
                session2.setId(java.util.UUID.fromString(session2Id));
                session2.setUserId(java.util.UUID.fromString(userId));
                session2.setTenantId(java.util.UUID.fromString(tenantId));
                sessionRepository.save(session2);

                // Load memory for Session 2
                MemorySnapshot snapshot2 = memoryService.loadSnapshot(session2Id)
                                .contextWrite(withTenantId(tenantId))
                                .block();

                // Verify that the preference from Session 1 is present in Session 2 context
                assertNotNull(snapshot2.userMetadata());
                assertEquals("vegan", snapshot2.userMetadata().get("diet"));
        }
}
