package com.vnova.core.memory.record.api;

import com.vnova.core.application.AiClient;
import com.vnova.core.application.ExecutionClient;
import com.vnova.core.bootstrap.DatabaseValidationRunner;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.events.TenantAccessViolationEvent;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;
import redis.embedded.RedisServer;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class MemoryRecordSecurityIntegrationTest {

    private static final int REDIS_PORT = 6373;
    private static final String JWT_SECRET = "test_secret_key_for_vnova_platform";
    private static RedisServer redisServer;

    @BeforeAll
    static void startRedis() {
        redisServer = new RedisServer(REDIS_PORT);
        redisServer.start();
    }

    @AfterAll
    static void stopRedis() {
        if (redisServer != null) {
            redisServer.stop();
        }
    }

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", () -> "localhost");
        registry.add("spring.data.redis.port", () -> REDIS_PORT);
    }

    @Autowired
    private WebTestClient webTestClient;

    @SpyBean
    private EventPublisher eventPublisher;

    @MockBean
    private DatabaseValidationRunner databaseValidationRunner;

    @MockBean
    private AiClient aiClient;

    @MockBean
    private ExecutionClient executionClient;

    @BeforeEach
    void clearSpyInteractions() {
        reset(eventPublisher);
    }

    @Test
    void shouldBlockCrossTenantReadAccessWith403AndEmitAuditEvent() {
        String namespace = "core:agent:session-read-" + UUID.randomUUID() + ":tenant-b";
        String key = "memory-key-read";
        createRecordAsTenant("tenant-b", "session-owner-read", namespace, key, Map.of("state", "baseline"));

        webTestClient.get()
                .uri("/memory/" + namespace + "/" + key)
                .headers(h -> applyAuthHeaders(h, "tenant-a", "session-attacker-read"))
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.error").isEqualTo("MEMORY_ACCESS_DENIED");

        verifyTenantViolationEvent(namespace, "tenant-a", "tenant-b");
    }

    @Test
    void shouldBlockCrossTenantUpdateWith403AndPreventPartialUpdate() {
        String namespace = "core:agent:session-update-" + UUID.randomUUID() + ":tenant-b";
        String key = "memory-key-update";
        long version = createRecordAsTenant("tenant-b", "session-owner-update", namespace, key, Map.of("state", "v1"));

        Map<String, Object> updatePayload = new HashMap<>();
        updatePayload.put("expectedVersion", version);
        updatePayload.put("value", Map.of("state", "hacked-by-tenant-a"));
        updatePayload.put("ttlSeconds", 300);
        updatePayload.put("metadata", Map.of("source", "attack"));
        updatePayload.put("updatedBy", "tenant-a");
        updatePayload.put("idempotencyKey", UUID.randomUUID().toString());

        webTestClient.put()
                .uri("/memory/" + namespace + "/" + key)
                .headers(h -> applyAuthHeaders(h, "tenant-a", "session-attacker-update"))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updatePayload)
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.error").isEqualTo("MEMORY_ACCESS_DENIED");

        webTestClient.get()
                .uri("/memory/" + namespace + "/" + key)
                .headers(h -> applyAuthHeaders(h, "tenant-b", "session-owner-update"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.version").isEqualTo((int) version)
                .jsonPath("$.deleted").isEqualTo(false)
                .jsonPath("$.value.state").isEqualTo("v1");

        verifyTenantViolationEvent(namespace, "tenant-a", "tenant-b");
    }

    @Test
    void shouldBlockCrossTenantDeleteWith403AndPreventPartialDelete() {
        String namespace = "core:agent:session-delete-" + UUID.randomUUID() + ":tenant-b";
        String key = "memory-key-delete";
        long version = createRecordAsTenant("tenant-b", "session-owner-delete", namespace, key, Map.of("state", "v1"));

        webTestClient.delete()
                .uri(uriBuilder -> uriBuilder.path("/memory/{namespace}/{key}")
                        .queryParam("expectedVersion", version)
                        .queryParam("deletedBy", "tenant-a")
                        .queryParam("reason", "cross-tenant-delete")
                        .build(namespace, key))
                .headers(h -> applyAuthHeaders(h, "tenant-a", "session-attacker-delete"))
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.error").isEqualTo("MEMORY_ACCESS_DENIED");

        webTestClient.get()
                .uri("/memory/" + namespace + "/" + key)
                .headers(h -> applyAuthHeaders(h, "tenant-b", "session-owner-delete"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.version").isEqualTo((int) version)
                .jsonPath("$.deleted").isEqualTo(false)
                .jsonPath("$.value.state").isEqualTo("v1");

        verifyTenantViolationEvent(namespace, "tenant-a", "tenant-b");
    }

    @Test
    void shouldBlockDirectIdBasedVersionAccessWith403() {
        String namespace = "core:agent:session-direct-" + UUID.randomUUID() + ":tenant-b";
        String key = "memory-key-direct";
        long version = createRecordAsTenant("tenant-b", "session-owner-direct", namespace, key, Map.of("state", "v1"));

        webTestClient.get()
                .uri(uriBuilder -> uriBuilder.path("/memory/{namespace}/{key}")
                        .queryParam("version", version)
                        .build(namespace, key))
                .headers(h -> applyAuthHeaders(h, "tenant-a", "session-attacker-direct"))
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.error").isEqualTo("MEMORY_ACCESS_DENIED");

        verifyTenantViolationEvent(namespace, "tenant-a", "tenant-b");
    }

    @Test
    void shouldBlockConcurrentCrossTenantAttackAndKeepRecordUnchanged() throws Exception {
        String namespace = "core:agent:session-concurrent-" + UUID.randomUUID() + ":tenant-b";
        String key = "memory-key-concurrent";
        long version = createRecordAsTenant("tenant-b", "session-owner-concurrent", namespace, key,
                Map.of("state", "v1"));

        int attempts = 20;
        ExecutorService executor = Executors.newFixedThreadPool(8);
        List<Future<Integer>> futures = new ArrayList<>();

        for (int i = 0; i < attempts; i++) {
            final int index = i;
            futures.add(executor.submit(new Callable<Integer>() {
                @Override
                public Integer call() {
                    Map<String, Object> payload = new HashMap<>();
                    payload.put("expectedVersion", version);
                    payload.put("value", Map.of("state", "attack-" + index));
                    payload.put("ttlSeconds", 300);
                    payload.put("metadata", Map.of("source", "concurrent-attack"));
                    payload.put("updatedBy", "tenant-a");
                    payload.put("idempotencyKey", UUID.randomUUID().toString());

                    EntityExchangeResult<byte[]> result = webTestClient.put()
                            .uri("/memory/" + namespace + "/" + key)
                            .headers(h -> applyAuthHeaders(h, "tenant-a", "session-attacker-" + index))
                            .contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(payload)
                            .exchange()
                            .expectBody()
                            .returnResult();
                    return result.getStatus().value();
                }
            }));
        }

        for (Future<Integer> future : futures) {
            assertEquals(403, future.get());
        }
        executor.shutdown();

        webTestClient.get()
                .uri("/memory/" + namespace + "/" + key)
                .headers(h -> applyAuthHeaders(h, "tenant-b", "session-owner-concurrent"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.version").isEqualTo((int) version)
                .jsonPath("$.deleted").isEqualTo(false)
                .jsonPath("$.value.state").isEqualTo("v1");

        verify(eventPublisher, timeout(4000).atLeastOnce()).publish(argThat(event ->
                event instanceof TenantAccessViolationEvent tv
                        && namespace.equals(tv.getEntityId())
                        && "tenant-a".equals(tv.getRequestedTenantId())
                        && "tenant-b".equals(tv.getActualTenantId())
                        && "tenant-a".equals(tv.getTenantId())));
    }

    private long createRecordAsTenant(String tenantId, String sessionId, String namespace, String key,
            Map<String, Object> value) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("namespace", namespace);
        payload.put("key", key);
        payload.put("value", value);
        payload.put("ttlSeconds", 300);
        payload.put("metadata", Map.of("source", "security-test"));
        payload.put("createdBy", tenantId);
        payload.put("idempotencyKey", UUID.randomUUID().toString());

        EntityExchangeResult<Map> result = webTestClient.post()
                .uri("/memory")
                .headers(h -> applyAuthHeaders(h, tenantId, sessionId))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Map.class)
                .returnResult();

        Map body = result.getResponseBody();
        assertNotNull(body);
        Number version = (Number) body.get("version");
        assertNotNull(version);
        assertTrue(version.longValue() >= 1);
        return version.longValue();
    }

    private void verifyTenantViolationEvent(String entityId, String requestedTenantId, String actualTenantId) {
        verify(eventPublisher, timeout(2000).atLeastOnce()).publish(argThat(event ->
                event instanceof TenantAccessViolationEvent tv
                        && entityId.equals(tv.getEntityId())
                        && requestedTenantId.equals(tv.getRequestedTenantId())
                        && actualTenantId.equals(tv.getActualTenantId())
                        && requestedTenantId.equals(tv.getTenantId())));
    }

    private void applyAuthHeaders(HttpHeaders headers, String tenantId, String sessionId) {
        headers.setBearerAuth(tokenForTenant(tenantId));
        headers.set("X-Tenant-Id", tenantId);
        headers.set("X-Session-Id", sessionId);
    }

    private String tokenForTenant(String tenantId) {
        SecretKey key = Keys.hmacShaKeyFor(JWT_SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .claim("tenant_id", tenantId)
                .signWith(key)
                .compact();
    }
}
