package com.vnova.core.turn.repository;

import com.vnova.core.turn.entity.TurnEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Reactive repository for persisting conversation turns into the database.
 */
@Repository
public interface TurnRepository extends ReactiveCrudRepository<TurnEntity, UUID> {
    Mono<Long> countBySessionId(UUID sessionId);
}
