package com.vnova.core.memory.service;

import com.vnova.core.exception.SessionExpiredException;
import com.vnova.core.exception.TenantAccessDeniedException;
import com.vnova.core.memory.config.SessionMemoryProperties;
import com.vnova.core.memory.metrics.SessionMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link SessionMemoryService}.
 * Uses mocked {@link ReactiveRedisTemplate} — no running Redis required.
 */
@ExtendWith(MockitoExtension.class)
class SessionMemoryServiceTest {

        @Mock
        private ReactiveRedisTemplate<String, String> redisTemplate;

        @Mock
        private ReactiveValueOperations<String, String> valueOps;

        private SessionMemoryProperties properties;
        private SessionMemoryService service;

        @BeforeEach
        void setUp() {
                properties = new SessionMemoryProperties();
                properties.setTtlMinutes(15);
                SessionMetrics metrics = new SessionMetrics(new SimpleMeterRegistry());
                service = new SessionMemoryService(redisTemplate, properties, metrics,
                                new com.fasterxml.jackson.databind.ObjectMapper());
        }

        // ── createSession ──

        @Test
        @DisplayName("createSession should SET key with correct TTL in seconds")
        void createSessionShouldSetKeyWithTtl() {
                when(redisTemplate.opsForValue()).thenReturn(valueOps);
                when(valueOps.set(anyString(), anyString(), any(Duration.class)))
                                .thenReturn(Mono.just(true));

                StepVerifier.create(withTenant("t1",
                                service.createSession("t1", "s1", "{\"tenantId\":\"t1\",\"data\":\"test\"}")))
                                .expectNext(true)
                                .verifyComplete();

                ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
                verify(valueOps).set(eq("session:t1:s1"), eq("{\"tenantId\":\"t1\",\"data\":\"test\"}"),
                                ttlCaptor.capture());

                assertEquals(900L, ttlCaptor.getValue().getSeconds(), "15 minutes = 900 seconds");
        }

        @Test
        @DisplayName("createSession should throw TenantAccessDeniedException on tenant mismatch in payload")
        void createSessionShouldThrowOnTenantMismatch() {
                StepVerifier.create(
                                withTenant("t1", service.createSession("t1", "s1", "{\"tenantId\":\"attack-tenant\"}")))
                                .expectErrorMatches(ex -> {
                                        TenantAccessDeniedException tade = (TenantAccessDeniedException) ex;
                                        return "t1".equals(tade.getRequestTenantId()) &&
                                                        "attack-tenant".equals(tade.getSessionTenantId());
                                })
                                .verify();
        }

        @Test
        @DisplayName("createSession should use configured TTL, not hardcoded")
        void createSessionShouldUseConfiguredTtl() {
                properties.setTtlMinutes(30);

                when(redisTemplate.opsForValue()).thenReturn(valueOps);
                when(valueOps.set(anyString(), anyString(), any(Duration.class)))
                                .thenReturn(Mono.just(true));

                StepVerifier.create(withTenant("t1", service.createSession("t1", "s1", "{\"tenantId\":\"t1\"}")))
                                .expectNext(true)
                                .verifyComplete();

                ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
                verify(valueOps).set(anyString(), anyString(), ttlCaptor.capture());

                assertEquals(1800L, ttlCaptor.getValue().getSeconds(), "30 minutes = 1800 seconds");
        }

        // ── updateSession (sliding TTL) ──

        @Test
        @DisplayName("updateSession should SET key with refreshed TTL")
        void updateSessionShouldSetKeyWithRefreshedTtl() {
                when(redisTemplate.opsForValue()).thenReturn(valueOps);
                when(valueOps.set(anyString(), anyString(), any(Duration.class)))
                                .thenReturn(Mono.just(true));

                StepVerifier.create(withTenant("t1", service.updateSession("s1", "{\"updated\":true}")))
                                .expectNext(true)
                                .verifyComplete();

                ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
                verify(valueOps).set(eq("session:t1:s1"), eq("{\"updated\":true}"), ttlCaptor.capture());

                assertEquals(900L, ttlCaptor.getValue().getSeconds(),
                                "Update should reset TTL to full configured duration (15m = 900s)");
        }

        @Test
        @DisplayName("updateSession should use latest configured TTL")
        void updateSessionShouldUseLatestConfiguredTtl() {
                properties.setTtlMinutes(45);

                when(redisTemplate.opsForValue()).thenReturn(valueOps);
                when(valueOps.set(anyString(), anyString(), any(Duration.class)))
                                .thenReturn(Mono.just(true));

                StepVerifier.create(withTenant("t1", service.updateSession("s1", "{}")))
                                .expectNext(true)
                                .verifyComplete();

                ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
                verify(valueOps).set(anyString(), anyString(), ttlCaptor.capture());

                assertEquals(2700L, ttlCaptor.getValue().getSeconds(), "45 minutes = 2700 seconds");
        }

        // ── refreshTtl ──

        @Test
        @DisplayName("refreshTtl should call EXPIRE with configured TTL")
        void refreshTtlShouldCallExpire() {
                when(redisTemplate.expire(anyString(), any(Duration.class)))
                                .thenReturn(Mono.just(true));

                StepVerifier.create(withTenant("t1", service.refreshTtl("s1")))
                                .expectNext(true)
                                .verifyComplete();

                ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
                verify(redisTemplate).expire(eq("session:t1:s1"), ttlCaptor.capture());

                assertEquals(900L, ttlCaptor.getValue().getSeconds(),
                                "EXPIRE should use full configured TTL (15m = 900s)");
        }

        @Test
        @DisplayName("refreshTtl should return false when key does not exist")
        void refreshTtlShouldReturnFalseForMissingKey() {
                when(redisTemplate.expire(anyString(), any(Duration.class)))
                                .thenReturn(Mono.just(false));

                StepVerifier.create(withTenant("t1", service.refreshTtl("gone")))
                                .expectNext(false)
                                .verifyComplete();
        }

        // ── getSession (no TTL change) ──

        @Test
        @DisplayName("getSession should return stored data without resetting TTL")
        void getSessionShouldReturnDataWithoutTtlReset() {
                when(redisTemplate.opsForValue()).thenReturn(valueOps);
                when(valueOps.get("session:t1:s1")).thenReturn(Mono.just("{\"tenantId\":\"t1\",\"foo\":\"bar\"}"));

                StepVerifier.create(withTenant("t1", service.getSession("s1")))
                                .expectNext("{\"tenantId\":\"t1\",\"foo\":\"bar\"}")
                                .verifyComplete();

                // Verify EXPIRE was never called — reads must not reset TTL
                verify(redisTemplate, never()).expire(anyString(), any(Duration.class));
        }

        @Test
        @DisplayName("getSession should throw TenantAccessDeniedException on tenant mismatch in stored data")
        void getSessionShouldThrowOnTenantMismatch() {
                when(redisTemplate.opsForValue()).thenReturn(valueOps);
                // Tenant T1 attempts to access session s1, but stored data says it belongs to
                // T2
                when(valueOps.get("session:t1:s1")).thenReturn(Mono.just("{\"tenantId\":\"t2\"}"));

                StepVerifier.create(withTenant("t1", service.getSession("s1")))
                                .expectErrorMatches(ex -> {
                                        TenantAccessDeniedException tade = (TenantAccessDeniedException) ex;
                                        return "s1".equals(tade.getSessionId()) &&
                                                        "t1".equals(tade.getRequestTenantId()) &&
                                                        "t2".equals(tade.getSessionTenantId());
                                })
                                .verify();
        }

        @Test
        @DisplayName("getSession should throw SessionExpiredException for expired/missing key")
        void getSessionShouldThrowWhenMissing() {
                when(redisTemplate.opsForValue()).thenReturn(valueOps);
                when(valueOps.get("session:t1:missing")).thenReturn(Mono.empty());

                StepVerifier.create(withTenant("t1", service.getSession("missing")))
                                .expectError(SessionExpiredException.class)
                                .verify();
        }
        // ── sessionExists (no TTL change) ──

        @Test
        @DisplayName("sessionExists should return true without resetting TTL")
        void sessionExistsShouldReturnTrueWithoutTtlReset() {
                when(redisTemplate.hasKey("session:t1:s1")).thenReturn(Mono.just(true));

                StepVerifier.create(withTenant("t1", service.sessionExists("s1")))
                                .expectNext(true)
                                .verifyComplete();

                verify(redisTemplate, never()).expire(anyString(), any(Duration.class));
        }

        @Test
        @DisplayName("sessionExists should return false for missing key")
        void sessionExistsShouldReturnFalse() {
                when(redisTemplate.hasKey("session:t1:gone")).thenReturn(Mono.just(false));

                StepVerifier.create(withTenant("t1", service.sessionExists("gone")))
                                .expectNext(false)
                                .verifyComplete();
        }

        // ── deleteSession ──

        @Test
        @DisplayName("deleteSession should return true when key was deleted")
        void deleteSessionShouldReturnTrueOnSuccess() {
                when(redisTemplate.delete("session:t1:s1")).thenReturn(Mono.just(1L));

                StepVerifier.create(withTenant("t1", service.deleteSession("s1")))
                                .expectNext(true)
                                .verifyComplete();
        }

        @Test
        @DisplayName("deleteSession should return false when key did not exist")
        void deleteSessionShouldReturnFalseWhenMissing() {
                when(redisTemplate.delete("session:t1:gone")).thenReturn(Mono.just(0L));

                StepVerifier.create(withTenant("t1", service.deleteSession("gone")))
                                .expectNext(false)
                                .verifyComplete();
        }

        // ── Helpers ──

        private <T> Mono<T> withTenant(String tenantId, Mono<T> publisher) {
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                tenantId, null, java.util.List.of());
                return publisher.contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
        }
}
