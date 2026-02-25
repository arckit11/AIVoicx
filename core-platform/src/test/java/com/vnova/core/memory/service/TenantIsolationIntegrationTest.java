package com.vnova.core.memory.service;

import com.vnova.core.events.EventPublisher;
import com.vnova.core.events.TenantAccessViolationEvent;
import com.vnova.core.exception.ErrorCodes;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import redis.embedded.RedisServer;
import com.vnova.core.application.AiClient;
import com.vnova.core.application.ExecutionClient;

import java.io.IOException;

import static org.mockito.Mockito.*;

/**
 * Integration test verifying strict tenant isolation.
 * Validates that Tenant B cannot access Tenant A's session data.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public class TenantIsolationIntegrationTest {

    private static final String TENANT_A = "tenant-a";
    private static final String TENANT_B = "tenant-b";
    private static final String SESSION_ID = "shared-session-id";
    private static final int REDIS_PORT = 6371;

    private static RedisServer redisServer;

    @BeforeAll
    static void startRedis() throws IOException {
        redisServer = new RedisServer(REDIS_PORT);
        redisServer.start();
    }

    @AfterAll
    static void stopRedis() {
        if (redisServer != null) {
            redisServer.stop();
        }
    }

    @Autowired
    private WebTestClient webTestClient;

    @SpyBean
    private EventPublisher eventPublisher;

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("reactiveStringRedisTemplate")
    private ReactiveRedisTemplate<String, String> redisTemplate;

    @MockBean
    private com.vnova.core.bootstrap.DatabaseValidationRunner databaseValidationRunner;

    @MockBean
    private AiClient aiClient;

    @MockBean
    private ExecutionClient executionClient;

    @org.springframework.test.context.DynamicPropertySource
    static void redisProperties(org.springframework.test.context.DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", () -> "localhost");
        registry.add("spring.data.redis.port", () -> REDIS_PORT);
    }

    @BeforeEach
    void setUp() {
        // Clear redis before each test
        redisTemplate.execute(conn -> conn.serverCommands().flushAll()).blockLast();
    }

    @Test
    @DisplayName("Should return 403 and log audit event when Tenant B tries to access Tenant A's session")
    void shouldBlockCrossTenantAccess() {
        // 1. Create session under Tenant A (directly via Redis to ensure it exists)
        String sessionKey = "session:" + TENANT_A + ":" + SESSION_ID;
        String sessionData = "{\"tenantId\":\"" + TENANT_A + "\", \"data\":\"highly-sensitive-secret\"}";
        redisTemplate.opsForValue().set(sessionKey, sessionData).block();

        // 2. Attempt to access session using Tenant B via REST API
        com.vnova.contracts.conversation.ConversationRequest request = new com.vnova.contracts.conversation.ConversationRequest(
                SESSION_ID, TENANT_B, "Hello", java.util.Map.of());

        webTestClient.post()
                .uri("/api/v1/conversation")
                .header("X-Tenant-Id", TENANT_B) // Simulated tenant identity
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.error").isEqualTo(ErrorCodes.TENANT_ACCESS_DENIED)
                .jsonPath("$.message").isEqualTo("Access to session denied: Tenant mismatch.")
                .jsonPath("$.data").doesNotExist(); // Ensure sensitive data is not returned

        // 3. Verify audit log event was published by GlobalExceptionHandler
        verify(eventPublisher, timeout(2000)).publish(argThat(event -> {
            if (event instanceof TenantAccessViolationEvent tv) {
                return SESSION_ID.equals(tv.getSessionId()) &&
                        TENANT_B.equals(tv.getRequestTenantId()) &&
                        TENANT_A.equals(tv.getSessionTenantId());
            }
            return false;
        }));
    }
}
