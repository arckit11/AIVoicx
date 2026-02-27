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
 *
 * <p>
 * Each session is stored as a single Redis key using the format
 * {@code session:{tenantId}:{sessionId}}. The key is created with a
 * native Redis TTL derived from
 * {@link SessionMemoryProperties#getTtlSeconds()}.
 *
 * <p>
 * <strong>Sliding TTL:</strong> Every write operation ({@code createSession},
 * {@code updateSession}) resets the key's expiration via Redis {@code EXPIRE}.
 * Read operations ({@code getSession}, {@code sessionExists}) never modify
 * the TTL — only genuine activity extends the session lifetime.
 *
 * <p>
 * <strong>Metrics:</strong> Session lifecycle events are reported via
 * {@link SessionMetrics} for Prometheus monitoring.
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

    // ── Write operations (reset TTL) ──

    /**
     * Stores session data in Redis with a TTL derived from the configured
     * {@code memory.session.ttl-minutes}. Increments the active session gauge.
     *
     * @param sessionId   the session identifier
     * @param sessionData JSON-serialized session payload
     * @return {@code Mono<Boolean>} indicating success
     */
    public Mono<Boolean> createSession(String sessionId, String sessionData) {
        return com.vnova.core.authorization.ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> {
                    String key = buildKey(tenantId, sessionId);
                    Duration ttl = sessionMemoryProperties.getTtlDuration();

                    log.debug("Creating Redis session key={} ttl={}s", key, ttl.getSeconds());

                    return validateTenantOwnership(tenantId, sessionData)
                            .then(redisTemplate.opsForValue()
                                    .set(key, sessionData, ttl))
                            .doOnSuccess(ok -> {
                                if (Boolean.TRUE.equals(ok)) {
                                    sessionMetrics.sessionCreated(tenantId);
                                }
                            });
                });
    }

    /**
     * Updates an existing session's data and <strong>resets the TTL</strong>
     * (sliding expiration). Uses {@code SET} with the configured TTL so the
     * key is not unnecessarily recreated — Redis overwrites in place.
     *
     * @param sessionId   the session identifier
     * @param sessionData the updated JSON-serialized session payload
     * @return {@code Mono<Boolean>} indicating success
     */
    public Mono<Boolean> updateSession(String sessionId, String sessionData) {
        return com.vnova.core.authorization.ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> {
                    String key = buildKey(tenantId, sessionId);
                    Duration ttl = sessionMemoryProperties.getTtlDuration();

                    log.debug("Updating Redis session tenantId={} sessionId={} (sliding TTL reset to {}s)",
                            tenantId, sessionId, ttl.getSeconds());

                    return validateTenantOwnership(tenantId, sessionData)
                            .then(redisTemplate.opsForValue()
                                    .set(key, sessionData, ttl));
                });
    }

    /**
     * Resets the TTL on an existing session key without modifying its data.
     * Uses the Redis {@code EXPIRE} command — the key is never recreated.
     *
     * <p>
     * This should be called on write-path operations where the caller
     * does not need to replace the session payload but still wants to
     * signal activity (e.g. context updates, turn saves).
     *
     * @param sessionId the session identifier
     * @return {@code Mono<Boolean>} — true if the key exists and TTL was set
     */
    public Mono<Boolean> refreshTtl(String sessionId) {
        return com.vnova.core.authorization.ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> {
                    String key = buildKey(tenantId, sessionId);
                    Duration ttl = sessionMemoryProperties.getTtlDuration();

                    log.debug("Refreshing TTL on Redis session tenantId={} sessionId={} to {}s",
                            tenantId, sessionId, ttl.getSeconds());

                    return redisTemplate.expire(key, ttl);
                });
    }

    // ── Read operations (no TTL change) ──

    /**
     * Retrieves session data from Redis. Does <strong>not</strong> reset
     * the TTL — only write operations extend session lifetime.
     *
     * @param sessionId the session identifier
     * @return the stored session data
     * @throws SessionExpiredException if the key is missing or expired
     */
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

    /**
     * Checks whether a session key exists in Redis. Does <strong>not</strong>
     * reset the TTL.
     *
     * @param sessionId the session identifier
     * @return {@code Mono<Boolean>}
     */
    public Mono<Boolean> sessionExists(String sessionId) {
        return com.vnova.core.authorization.ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> {
                    String key = buildKey(tenantId, sessionId);
                    return redisTemplate.hasKey(key);
                });
    }

    // ── Lifecycle ──

    /**
     * Deletes a session key from Redis immediately. Decrements the active
     * session gauge on success.
     *
     * @param sessionId the session identifier
     * @return {@code Mono<Boolean>} — true if the key was removed
     */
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

    // ── Internal ──

    /**
     * Builds the Redis key following the convention
     * {@code session:{tenantId}:{sessionId}}.
     */
    private String buildKey(String tenantId, String sessionId) {
        return KEY_PREFIX + ":" + tenantId + ":" + sessionId;
    }

    /**
     * Validates that the tenantId in the session data matches the authenticated
     * tenantId.
     */
    private Mono<Void> validateTenantOwnership(String expectedTenantId, String sessionData) {
        try {
            JsonNode node = objectMapper.readTree(sessionData);
            String payloadTenantId = node.path("tenantId").asText();
            if (payloadTenantId.isBlank() || !payloadTenantId.equals(expectedTenantId)) {
<<<<<<< HEAD
=======
                return Mono.error(new TenantAccessViolationException("N/A", expectedTenantId, payloadTenantId));
>>>>>>> origin/dev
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
<<<<<<< HEAD
=======

    private Mono<String> checkTenantMismatch(String sessionId, String expectedTenantId, String sessionData) {
        try {
            JsonNode node = objectMapper.readTree(sessionData);
            String payloadTenantId = node.path("tenantId").asText();
            if (!payloadTenantId.equals(expectedTenantId)) {
                log.warn("Security Alert: Tenant mismatch for session {}. Expected={}, Found={}",
                        sessionId, expectedTenantId, payloadTenantId);
                return Mono.error(new TenantAccessViolationException(sessionId, expectedTenantId, payloadTenantId));
            }
            return Mono.just(sessionData);
        } catch (Exception e) {
            log.error("Failed to parse session data for tenant validation: {}", e.getMessage());
            return Mono.error(new InternalError("Session corruption detected"));
        }
    }
>>>>>>> origin/dev
}
