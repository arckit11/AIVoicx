package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Repository
public interface ConversationRepository extends R2dbcRepository<ConversationTurnEntity, UUID> {

    Flux<ConversationTurnEntity> findByTenantIdAndSessionIdOrderByCreatedAtAsc(UUID tenantId, UUID sessionId);

    Mono<Void> deleteByTenantIdAndSessionId(UUID tenantId, UUID sessionId);
}
