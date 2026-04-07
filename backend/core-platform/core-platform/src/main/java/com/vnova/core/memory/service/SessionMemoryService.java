package com.vnova.core.memory.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.exception.SessionExpiredException;
import com.vnova.core.exception.TenantAccessDeniedException;
import com.vnova.core.memory.config.SessionMemoryProperties;
import com.vnova.core.memory.metrics.SessionMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Reactive service for session memory storage backed by Redis.
 */
@Service
public class SessionMemoryService {

    private static final Logger log = LoggerFactory.getLogger(SessionMemoryService.class);
    private static final String KEY_PREFIX = "session";

    private final ReactiveRedisTemplate<String, String> redisTemplate;
    private final SessionMemoryProperties sessionMemoryProperties;
    private final SessionMetrics sessionMetrics;
    private final ObjectMapper objectMapper;

    public SessionMemoryService(
            @org.springframework.beans.factory.annotation.Qualifier("reactiveStringRedisTemplate") ReactiveRedisTemplate<String, String> redisTemplate,
            SessionMemoryProperties sessionMemoryProperties,
            SessionMetrics sessionMetrics,
            ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.sessionMemoryProperties = sessionMemoryProperties;
        this.sessionMetrics = sessionMetrics;
        this.objectMapper = objectMapper;
    }

    public Mono<Boolean> createSession(String sessionId, String sessionData) {
        return com.vnova.core.authorization.ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> {
                    String key = buildKey(tenantId, sessionId);
                    Duration ttl = Duration.ofSeconds(sessionMemoryProperties.getTtlSeconds());

                    log.debug("Creating Redis session key={} ttl={}s", key, ttl.getSeconds());

                    return validateTenantOwnership(tenantId, sessionData)
                            .then(redisTemplate.opsForValue().set(key, sessionData, ttl))
                            .doOnSuccess(ok -> {
                                if (Boolean.TRUE.equals(ok)) {
                                    sessionMetrics.sessionCreated(tenantId);
                                }
                            });
                });
    }

    public Mono<Boolean> updateSession(String sessionId, String sessionData) {
        return com.vnova.core.authorization.ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> {
                    String key = buildKey(tenantId, sessionId);
                    Duration ttl = Duration.ofSeconds(sessionMemoryProperties.getTtlSeconds());

                    log.debug("Updating Redis session tenantId={} sessionId={} (sliding TTL reset to {}s)",
                            tenantId, sessionId, ttl.getSeconds());

                    return validateTenantOwnership(tenantId, sessionData)
                            .then(redisTemplate.opsForValue().set(key, sessionData, ttl));
                });
    }

    public Mono<Boolean> refreshTtl(String sessionId) {
        return com.vnova.core.authorization.ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> {
                    String key = buildKey(tenantId, sessionId);
                    Duration ttl = Duration.ofSeconds(sessionMemoryProperties.getTtlSeconds());

                    log.debug("Refreshing TTL on Redis session tenantId={} sessionId={} to {}s",
                            tenantId, sessionId, ttl.getSeconds());

                    return redisTemplate.expire(key, ttl);
                });
    }

    public Mono<String> getSession(String sessionId) {
        return com.vnova.core.authorization.ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> {
                    String key = buildKey(tenantId, sessionId);
                    return redisTemplate.opsForValue().get(key)
                            .switchIfEmpty(Mono.defer(() -> {
                                sessionMetrics.sessionExpired(tenantId);
                                return Mono.error(new SessionExpiredException(sessionId, tenantId));
                            }))
                            .flatMap(data -> validateTenantOwnership(tenantId, data).thenReturn(data));
                });
    }

    public Mono<Boolean> sessionExists(String sessionId) {
        return com.vnova.core.authorization.ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> {
                    String key = buildKey(tenantId, sessionId);
                    return redisTemplate.hasKey(key);
                });
    }

    public Mono<Boolean> deleteSession(String sessionId) {
        return com.vnova.core.authorization.ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> {
                    String key = buildKey(tenantId, sessionId);
                    log.debug("Deleting Redis session tenantId={} sessionId={}", tenantId, sessionId);
                    return redisTemplate.delete(key)
                            .map(count -> count > 0)
                            .doOnSuccess(deleted -> {
                                if (Boolean.TRUE.equals(deleted)) {
                                    sessionMetrics.sessionDeleted(tenantId);
                                }
                            });
                });
    }

    private String buildKey(String tenantId, String sessionId) {
        return KEY_PREFIX + ":" + tenantId + ":" + sessionId;
    }

    private Mono<Void> validateTenantOwnership(String expectedTenantId, String sessionData) {
        try {
            JsonNode node = objectMapper.readTree(sessionData);
            String payloadTenantId = node.path("tenantId").asText();
            if (payloadTenantId.isBlank() || !payloadTenantId.equals(expectedTenantId)) {
                log.warn("Security Alert: Tenant mismatch. Expected={}, Found={}",
                        expectedTenantId, payloadTenantId);
                return Mono.error(new TenantAccessDeniedException("N/A", expectedTenantId, payloadTenantId));
            }
            return Mono.empty();
        } catch (Exception e) {
            log.error("Failed to parse session data: {}", e.getMessage());
            return Mono.error(new IllegalArgumentException("Invalid session data format"));
        }
    }
}
