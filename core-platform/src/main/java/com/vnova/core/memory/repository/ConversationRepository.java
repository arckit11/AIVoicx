package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface ConversationRepository extends org.springframework.data.repository.Repository<ConversationTurnEntity, String> {

    <S extends ConversationTurnEntity> Mono<S> save(S entity);

    Mono<ConversationTurnEntity> findByIdAndTenantId(String id, String tenantId);

    Flux<ConversationTurnEntity> findByTenantIdAndSessionIdOrderByCreatedAtAsc(String tenantId, String sessionId);

    Mono<Void> deleteByTenantIdAndSessionId(String tenantId, String sessionId);
}
