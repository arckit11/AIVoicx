package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.reactivestreams.Publisher;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * In-memory implementation for testing isolation.
 */
public class InMemoryConversationRepository implements ConversationRepository {
    private final List<ConversationTurnEntity> store = new ArrayList<>();

    @Override
    public Flux<ConversationTurnEntity> findByTenantIdAndSessionIdOrderByCreatedAtAsc(UUID tenantId, UUID sessionId) {
        return Flux.fromIterable(store.stream()
                .filter(t -> t.getTenantId() != null && t.getTenantId().equals(tenantId))
                .filter(t -> t.getSessionId() != null && t.getSessionId().equals(sessionId))
                .toList());
    }

    @Override
    public Mono<Void> deleteByTenantIdAndSessionId(UUID tenantId, UUID sessionId) {
        store.removeIf(t -> t.getTenantId() != null && t.getTenantId().equals(tenantId)
                && t.getSessionId() != null && t.getSessionId().equals(sessionId));
        return Mono.empty();
    }

    @Override
    public <S extends ConversationTurnEntity> Mono<S> save(S entity) {
        store.add(entity);
        return Mono.just(entity);
    }

    @Override
    public <S extends ConversationTurnEntity> Flux<S> saveAll(Iterable<S> entities) {
        entities.forEach(store::add);
        return Flux.fromIterable(entities);
    }

    @Override
    public <S extends ConversationTurnEntity> Flux<S> saveAll(Publisher<S> entityStream) {
        return Flux.from(entityStream).flatMap(this::save);
    }

    @Override
    public Mono<ConversationTurnEntity> findById(UUID id) {
        return Mono.justOrEmpty(store.stream().filter(t -> t.getId().equals(id)).findFirst());
    }

    @Override
    public Mono<ConversationTurnEntity> findById(Publisher<UUID> id) {
        return Mono.from(id).flatMap(this::findById);
    }

    @Override
    public Mono<Boolean> existsById(UUID id) {
        return Mono.just(store.stream().anyMatch(t -> t.getId().equals(id)));
    }

    @Override
    public Mono<Boolean> existsById(Publisher<UUID> id) {
        return Mono.from(id).flatMap(this::existsById);
    }

    @Override
    public Flux<ConversationTurnEntity> findAll() {
        return Flux.fromIterable(store);
    }

    @Override
    public Flux<ConversationTurnEntity> findAll(Sort sort) {
        return Flux.fromIterable(store);
    }

    @Override
    public Flux<ConversationTurnEntity> findAllById(Iterable<UUID> ids) {
        return Flux.fromIterable(store).filter(t -> {
            for (UUID id : ids) if (t.getId().equals(id)) return true;
            return false;
        });
    }

    @Override
    public Flux<ConversationTurnEntity> findAllById(Publisher<UUID> idStream) {
        return Flux.from(idStream).flatMap(this::findById);
    }

    @Override
    public Mono<Long> count() {
        return Mono.just((long) store.size());
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        store.removeIf(t -> t.getId().equals(id));
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteById(Publisher<UUID> id) {
        return Mono.from(id).flatMap(this::deleteById);
    }

    @Override
    public Mono<Void> delete(ConversationTurnEntity entity) {
        store.remove(entity);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAllById(Iterable<? extends UUID> ids) {
        ids.forEach(this::deleteById);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll(Iterable<? extends ConversationTurnEntity> entities) {
        entities.forEach(store::remove);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll(Publisher<? extends ConversationTurnEntity> entityStream) {
        return Flux.from(entityStream).flatMap(this::delete).then();
    }

    @Override
    public Mono<Void> deleteAll() {
        store.clear();
        return Mono.empty();
    }

    @Override
    public <S extends ConversationTurnEntity> Mono<S> findOne(Example<S> example) {
        return Mono.empty();
    }

    @Override
    public <S extends ConversationTurnEntity> Flux<S> findAll(Example<S> example) {
        return Flux.empty();
    }

    @Override
    public <S extends ConversationTurnEntity> Flux<S> findAll(Example<S> example, Sort sort) {
        return Flux.empty();
    }

    @Override
    public <S extends ConversationTurnEntity> Mono<Long> count(Example<S> example) {
        return Mono.just(0L);
    }

    @Override
    public <S extends ConversationTurnEntity> Mono<Boolean> exists(Example<S> example) {
        return Mono.just(false);
    }

    @Override
    public <S extends ConversationTurnEntity, R, P extends Publisher<R>> P findBy(Example<S> example, Function<FluentQuery.ReactiveFluentQuery<S>, P> queryFunction) {
        return null;
    }
}
