package com.vnova.core.memory;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.ConversationRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.service.MemoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import com.vnova.core.application.AiClient;
import com.vnova.core.application.ExecutionClient;
import com.vnova.core.validation.RequestValidator;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:persistence_test;DB_CLOSE_DELAY=-1")
@Transactional
class ConversationPersistenceIntegrationTest {

        @Autowired
        private MemoryService memoryService;

        @MockBean
        private AiClient aiClient;

        @MockBean
        private ExecutionClient executionClient;

        @MockBean
        private RequestValidator requestValidator;

        @Autowired
        private ConversationRepository conversationRepository;

        @Autowired
        private SessionRepository sessionRepository;

        @org.junit.jupiter.api.AfterEach
        void clearTenant() {
                TenantContextHolder.clear();
        }

        @Test
        void shouldPersistAndOrderTurnsCorrectly() {
                // 1. Create a session
                String sessionId = UUID.randomUUID().toString();
                String tenantId = UUID.randomUUID().toString();
                String userId = UUID.randomUUID().toString();

                TenantContextHolder.set(new TenantContext(tenantId, sessionId));

                SessionEntity session = new SessionEntity();
                session.setId(UUID.fromString(sessionId));
                session.setTenantId(UUID.fromString(tenantId));
                session.setUserId(UUID.fromString(userId));
                sessionRepository.save(session).block();

                // 2. Save multiple turns
                withTenant(tenantId, memoryService.saveTurn(sessionId, "User 1", "Asst 1")).block();
                withTenant(tenantId, memoryService.saveTurn(sessionId, "User 2", "Asst 2")).block();

                // 3. Verify in repository
                List<ConversationTurnEntity> turns = conversationRepository
                                .findByTenantIdAndSessionIdOrderByCreatedAtAsc(UUID.fromString(tenantId),
                                                UUID.fromString(sessionId))
                                .collectList().block();
                assertEquals(4, turns.size(), "Should have 4 turns total");

                assertEquals("User 1", turns.get(0).getContent());
                assertEquals("Asst 1", turns.get(1).getContent());
                assertEquals("User 2", turns.get(2).getContent());
                assertEquals("Asst 2", turns.get(3).getContent());

                // 4. Load snapshot and verify history
                MemorySnapshot snapshot = withTenant(tenantId, memoryService.loadSnapshot(sessionId)).block();
                assertNotNull(snapshot);
                assertEquals(4, snapshot.recentTurns().size());
                assertEquals("User 1", snapshot.recentTurns().get(0).content());
                assertEquals("Asst 2", snapshot.recentTurns().get(3).content());
        }

        private <T> reactor.core.publisher.Mono<T> withTenant(String tenantId,
                        reactor.core.publisher.Mono<T> publisher) {
                org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                                tenantId, null, java.util.List.of());
                return publisher.contextWrite(
                                org.springframework.security.core.context.ReactiveSecurityContextHolder
                                                .withAuthentication(auth));
        }
}
