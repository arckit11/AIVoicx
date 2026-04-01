package com.vnova.core.session.repository;

import com.vnova.core.session.entity.ConversationSessionEntity;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Reactive repository for {@link ConversationSessionEntity}.
 *
 * <p>Extends {@link R2dbcRepository} to provide non-blocking CRUD operations
 * against the {@code conversation_sessions} table.</p>
 */
@Repository
public interface ConversationSessionRepository
        extends R2dbcRepository<ConversationSessionEntity, UUID> {

    /**
     * Finds all sessions belonging to a given tenant.
     *
     * @param tenantId the tenant UUID
     * @return a Flux of conversation sessions for the tenant
     */
    Flux<ConversationSessionEntity> findByTenantId(UUID tenantId);

    /**
     * Finds a specific session by its ID and tenant ID.
     * Used to enforce tenant isolation on reads.
     *
     * @param sessionId the session UUID
     * @param tenantId  the tenant UUID
     * @return the session if it exists and belongs to the tenant
     */
    Mono<ConversationSessionEntity> findBySessionIdAndTenantId(UUID sessionId, UUID tenantId);
}
