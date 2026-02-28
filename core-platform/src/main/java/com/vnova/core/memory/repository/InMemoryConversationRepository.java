package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Reactive in-memory implementation of ConversationRepository.
 */
@Repository
@Profile("test")
public class InMemoryConversationRepository implements ConversationRepository {

    private final List<ConversationTurnEntity> store = new ArrayList<>();

    @Override
    public <S extends ConversationTurnEntity> Mono<S> save(S entity) {
        if (entity.getTurnId() == null || entity.getTurnId().isBlank()) {
            entity.setTurnId(UUID.randomUUID().toString());
        }
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(Instant.now());
        }
        if (entity.getTenantId() == null || entity.getTenantId().isBlank()) {
            return Mono.error(new IllegalArgumentException("tenantId is required"));
        }
        store.add(entity);
        return Mono.just(entity);
    }

    @Override
    public Mono<ConversationTurnEntity> findByIdAndTenantId(String id, String tenantId) {
        return Mono.justOrEmpty(store.stream()
                .filter(t -> t.getTurnId() != null && t.getTurnId().equals(id))
                .filter(t -> t.getTenantId() != null && t.getTenantId().equals(tenantId))
                .findFirst());
    }

    @Override
    public Flux<ConversationTurnEntity> findByTenantIdAndSessionIdOrderByCreatedAtAsc(String tenantId, String sessionId) {
        return Flux.fromIterable(store.stream()
                .filter(t -> t.getTenantId() != null && t.getTenantId().equals(tenantId))
                .filter(t -> t.getSessionId() != null && t.getSessionId().equals(sessionId))
                .sorted(Comparator.comparing(ConversationTurnEntity::getCreatedAt))
                .collect(Collectors.toList()));
    }

    @Override
    public Mono<Void> deleteByTenantIdAndSessionId(String tenantId, String sessionId) {
        store.removeIf(t -> t.getTenantId() != null
                && t.getTenantId().equals(tenantId)
                && t.getSessionId() != null
                && t.getSessionId().equals(sessionId));
        return Mono.empty();
    }
}
