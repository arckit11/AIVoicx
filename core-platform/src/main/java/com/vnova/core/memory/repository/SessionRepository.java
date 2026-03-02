package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.SessionEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface SessionRepository extends R2dbcRepository<SessionEntity, UUID> {

    Mono<SessionEntity> findById(UUID id);

    @Query("SELECT s.id FROM sessions s WHERE s.tenant_id = :tenantId AND s.last_active_at < :threshold")
    Flux<UUID> findExpiredSessionIdsByTenantId(@Param("tenantId") UUID tenantId, @Param("threshold") Instant threshold);

    Mono<Void> deleteById(UUID id);
}
