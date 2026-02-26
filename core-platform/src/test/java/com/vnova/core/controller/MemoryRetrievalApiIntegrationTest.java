package com.vnova.core.controller;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.CorePlatformApplication;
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
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Integration test for MemoryController API.
 */
@SpringBootTest(classes = CorePlatformApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:memory_api_test;DB_CLOSE_DELAY=-1")
class MemoryRetrievalApiIntegrationTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private MemoryService memoryService;

    @MockBean
    private AiClient aiClient;

    @MockBean
    private ExecutionClient executionClient;

    @MockBean
    private RequestValidator requestValidator;

    @Test
    void shouldRetrieveMemorySnapshotBySessionId() {
        String sessionId = "test-api-" + java.util.UUID.randomUUID();

        // 1. Prepare data (Each saveTurn creates 2 turns: user + assistant)
        memoryService.saveTurn(sessionId, "User Message 1", "Assistant Message 1");
        memoryService.saveTurn(sessionId, "User Message 2", "Assistant Message 2");

        // 2. Call API
        webTestClient.get()
                .uri("/internal/memory/{sessionId}", sessionId)
                .exchange()
                .expectStatus().isOk()
                .expectBody(MemorySnapshot.class)
                .value(snapshot -> {
                    // 3. Verify
                    assertEquals(sessionId, snapshot.sessionId());
                    assertEquals(4, snapshot.recentTurns().size());

                    // Verify chronological order: User1 -> Assistant1 -> User2 -> Assistant2
                    assertEquals("User Message 1", snapshot.recentTurns().get(0).content());
                    assertEquals("Assistant Message 1", snapshot.recentTurns().get(1).content());
                    assertEquals("User Message 2", snapshot.recentTurns().get(2).content());
                    assertEquals("Assistant Message 2", snapshot.recentTurns().get(3).content());
                });
    }

    @Test
    void shouldReturnEmptySnapshotForUnknownSession() {
        String sessionId = "unknown-session";

        webTestClient.get()
                .uri("/internal/memory/{sessionId}", sessionId)
                .exchange()
                .expectStatus().isOk()
                .expectBody(MemorySnapshot.class)
                .value(snapshot -> {
                    assertEquals(sessionId, snapshot.sessionId());
                    assertEquals(0, snapshot.recentTurns().size());
                });
    }
}
