package com.vnova.core.memory.repository;

import java.time.Instant;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vnova.core.memory.entity.SessionEntity;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Repository
public interface SessionRepository extends R2dbcRepository<SessionEntity, UUID> {

    /**
     * ✅ TENANT-SCOPED: Find session by tenant and session ID.
     * Enforces tenant isolation at the repository layer.
     */
    @Query("SELECT * FROM sessions WHERE tenant_id = :tenantId AND id = :sessionId")
    Mono<SessionEntity> findByTenantIdAndSessionId(@Param("tenantId") UUID tenantId,
            @Param("sessionId") UUID sessionId);

    /**
     * ✅ TENANT-SCOPED: Find expired sessions for specific tenant only.
     */
    @Query("SELECT s.id FROM sessions s WHERE s.tenant_id = :tenantId AND s.last_active_at < :threshold")
    Flux<UUID> findExpiredSessionIdsByTenantId(@Param("tenantId") UUID tenantId, @Param("threshold") Instant threshold);

    /**
     * ✅ TENANT-SCOPED: Delete session by tenant and session ID.
     * Prevents cross-tenant deletion attacks.
     */
    @Query("DELETE FROM sessions WHERE tenant_id = :tenantId AND id = :sessionId")
    Mono<Void> deleteByTenantIdAndSessionId(@Param("tenantId") UUID tenantId, @Param("sessionId") UUID sessionId);

    /**
     * ⚠️ DEPRECATED - UNSAFE: Unscoped SessionId lookup.
     * 
     * @deprecated Use findByTenantIdAndSessionId() instead to enforce tenant
     *             isolation.
     *             This method MUST NOT be used in production; exists only for
     *             backward compatibility with tests.
     */
    @Deprecated(since = "2.0", forRemoval = true)
    Mono<SessionEntity> findById(UUID sessionId);

    /**
     * ⚠️ DEPRECATED - UNSAFE: Unscoped SessionId deletion.
     * 
     * @deprecated Use deleteByTenantIdAndSessionId() instead to enforce tenant
     *             isolation.
     *             This method MUST NOT be used in production; exists only for
     *             backward compatibility with tests.
     */
    @Deprecated(since = "2.0", forRemoval = true)
    Mono<Void> deleteById(UUID sessionId);
}
