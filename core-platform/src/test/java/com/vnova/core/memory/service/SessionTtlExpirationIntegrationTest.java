package com.vnova.core.memory.service;

import com.vnova.core.application.AiClient;
import com.vnova.core.application.ExecutionClient;
import com.vnova.core.exception.SessionExpiredException;
import com.vnova.core.memory.config.SessionMemoryProperties;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import redis.embedded.RedisServer;
import reactor.test.StepVerifier;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.junit.jupiter.api.BeforeEach;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test that validates Redis session TTL expiration using an
 * Embedded Redis instance.
 *
 * <p>
 * This bypasses Docker/Testcontainers requirements while still testing
 * against a real, fully functional Redis binary.
 */
@SpringBootTest
@ActiveProfiles("test")
class SessionTtlExpirationIntegrationTest {

        private static final String TENANT = "ttl-test-tenant";
        private static final String SESSION = "ttl-test-session";
        private static final int TTL_SECONDS = 2;
        private static final int REDIS_PORT = 6370; // Use non-standard port for test
        private static final String SESSION_KEY_FORMAT = "session:%s:%s";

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
        private SessionMemoryService sessionMemoryService;

        @Autowired
        private SessionMemoryProperties sessionMemoryProperties;

        @Autowired
        @org.springframework.beans.factory.annotation.Qualifier("reactiveStringRedisTemplate")
        private ReactiveRedisTemplate<String, String> redisTemplate;

        @MockBean
        private com.vnova.core.bootstrap.DatabaseValidationRunner databaseValidationRunner;

        @org.springframework.test.context.DynamicPropertySource
        static void redisProperties(org.springframework.test.context.DynamicPropertyRegistry registry) {
                registry.add("spring.data.redis.host", () -> "localhost");
                registry.add("spring.data.redis.port", () -> REDIS_PORT);
        }

        @MockBean
        private AiClient aiClient;

        @MockBean
        private ExecutionClient executionClient;

        @AfterEach
        void cleanup() {
                String key = String.format(SESSION_KEY_FORMAT, TENANT, SESSION);
                redisTemplate.delete(key).block();
        }

        @Test
        @DisplayName("Session should expire after TTL and throw SessionExpiredException")
        void sessionShouldExpireAfterTtl() throws InterruptedException {
                int originalTtl = sessionMemoryProperties.getTtlMinutes();
                sessionMemoryProperties.setTtlMinutes(0);

                try {
                        String key = String.format(SESSION_KEY_FORMAT, TENANT, SESSION);
                        String sessionData = "{\"user\":\"test\",\"context\":{}}";

                        Boolean created = redisTemplate.opsForValue()
                                        .set(key, sessionData, java.time.Duration.ofSeconds(TTL_SECONDS))
                                        .block();
                        assertTrue(Boolean.TRUE.equals(created), "Session should be created successfully");

                        // Verify exists
                        StepVerifier.create(withTenant(TENANT, sessionMemoryService.getSession(SESSION)))
                                        .assertNext(data -> {
                                                assertNotNull(data);
                                                assertTrue(data.contains("test"));
                                        })
                                        .verifyComplete();

                        // Wait for expiry
                        Thread.sleep((TTL_SECONDS + 1) * 1000L);

                        // Attempt to read -> expect SessionExpiredException
                        StepVerifier.create(withTenant(TENANT, sessionMemoryService.getSession(SESSION)))
                                        .expectErrorSatisfies(error -> {
                                                assertInstanceOf(SessionExpiredException.class, error);
                                                SessionExpiredException ex = (SessionExpiredException) error;
                                                assertEquals("SESSION_EXPIRED", ex.getErrorCode());
                                        })
                                        .verify();

                        // Verify no auto-recreation
                        StepVerifier.create(withTenant(TENANT, sessionMemoryService.sessionExists(SESSION)))
                                        .assertNext(exists -> assertFalse(exists))
                                        .verifyComplete();

                } finally {
                        sessionMemoryProperties.setTtlMinutes(originalTtl);
                }
        }

        @Test
        @DisplayName("SessionExpiredException should carry correct error code and identifiers")
        void expiredSessionShouldCarryStructuredErrorData() throws InterruptedException {
                String key = String.format(SESSION_KEY_FORMAT, TENANT, SESSION + "-err");
                String sessionData = "{\"user\":\"error-test\"}";

                redisTemplate.opsForValue()
                                .set(key, sessionData, java.time.Duration.ofSeconds(1))
                                .block();

                Thread.sleep(2000);

                StepVerifier.create(withTenant(TENANT, sessionMemoryService.getSession(SESSION + "-err")))
                                .expectErrorSatisfies(error -> {
                                        assertInstanceOf(SessionExpiredException.class, error);
                                        SessionExpiredException ex = (SessionExpiredException) error;
                                        assertEquals("SESSION_EXPIRED", ex.getErrorCode());
                                        assertEquals(SESSION + "-err", ex.getSessionId());
                                        assertEquals(TENANT, ex.getTenantId());
                                })
                                .verify();

                redisTemplate.delete(key).block();
        }

        private <T> reactor.core.publisher.Mono<T> withTenant(String tenantId,
                        reactor.core.publisher.Mono<T> publisher) {
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                tenantId, null, java.util.List.of());
                return publisher.contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
        }
}
