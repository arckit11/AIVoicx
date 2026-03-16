package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import org.reactivestreams.Publisher;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;
import java.util.function.Function;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.Comparator;

/**
 * Reactive in-memory implementation for testing.
 */
public class InMemoryConversationRepository implements ConversationRepository {

    private final List<ConversationTurnEntity> store = new CopyOnWriteArrayList<>();

    @Override
    public Flux<ConversationTurnEntity> findByTenantIdAndSessionIdOrderByCreatedAtAsc(UUID tenantId,
            UUID sessionId) {
        return Flux.fromIterable(store.stream()
                .filter(t -> t.getSessionId() != null && t.getSessionId().equals(sessionId) &&
                        t.getTenantId() != null && t.getTenantId().equals(tenantId))
                .sorted((t1, t2) -> {
                    if (t1.getCreatedAt() == null && t2.getCreatedAt() == null)
                        return 0;
                    if (t1.getCreatedAt() == null)
                        return 1;
                    if (t2.getCreatedAt() == null)
                        return -1;
                    return t1.getCreatedAt().compareTo(t2.getCreatedAt());
                })
                .collect(Collectors.toList()));
    }

    @Override
    public Mono<Void> deleteByTenantIdAndSessionId(UUID tenantId, UUID sessionId) {
        store.removeIf(t -> t.getSessionId() != null && t.getSessionId().equals(sessionId) &&
                t.getTenantId() != null && t.getTenantId().equals(tenantId));
        return Mono.empty();
    }

    @Override
public <S extends ConversationTurnEntity> Mono<S> save(S entity) {

    long seq = sequence.incrementAndGet();

    if (entity.getId() == null) {
        entity.setId(UUID.nameUUIDFromBytes(
                ("conversation-turn-" + seq).getBytes()));
    }

    if (entity.getCreatedAt() == null) {
        entity.setCreatedAt(Instant.ofEpochMilli(seq));
    }

    if (entity.getTenantId() == null) {
        return Mono.error(new IllegalArgumentException("tenantId is required"));
    }

    store.add(entity);
    return Mono.just(entity);
}

    public Mono<ConversationTurnEntity> findByIdAndTenantId(UUID id, UUID tenantId) {
        return Mono.justOrEmpty(store.stream()
                .filter(t -> t.getId() != null && t.getId().equals(id))
                .filter(t -> t.getTenantId() != null && t.getTenantId().equals(tenantId))
                .findFirst());
    }

    @Override
    public Mono<Void> deleteAll() {
        store.clear();
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll(Iterable<? extends ConversationTurnEntity> entities) {
        entities.forEach(store::remove);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll(Publisher<? extends ConversationTurnEntity> entityStream) {
        return Flux.from(entityStream).doOnNext(store::remove).then();
    }

    @Override
    public Mono<Void> deleteAllById(Iterable<? extends UUID> ids) {
        ids.forEach(this::deleteById);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        store.removeIf(t -> t.getId() != null && t.getId().equals(id));
        return Mono.empty();
    }

    @Override
    public Mono<Void> delete(ConversationTurnEntity entity) {
        store.remove(entity);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteById(Publisher<UUID> id) {
        return Mono.from(id).flatMap(this::deleteById);
    }

    @Override
    public Mono<Boolean> existsById(UUID id) {
        return Mono.just(store.stream().anyMatch(t -> t.getId() != null && t.getId().equals(id)));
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
    public Mono<Long> count() {
        return Mono.just((long) store.size());
    }

    @Override
    public Flux<ConversationTurnEntity> findAll(Sort sort) {
        return Flux.fromIterable(store);
    }

    @Override
    public Flux<ConversationTurnEntity> findAllById(Iterable<UUID> ids) {
        List<UUID> idList = new ArrayList<>();
        ids.forEach(idList::add);
        return Flux.fromIterable(store).filter(t -> idList.contains(t.getId()));
    }

    @Override
    public Flux<ConversationTurnEntity> findAllById(Publisher<UUID> idStream) {
        return Flux.from(idStream).flatMap(this::findById);
    }

    @Override
    public Mono<ConversationTurnEntity> findById(UUID id) {
        return Mono.justOrEmpty(store.stream().filter(t -> t.getId() != null && t.getId().equals(id)).findFirst());
    }

    @Override
    public Mono<ConversationTurnEntity> findById(Publisher<UUID> id) {
        return Mono.from(id).flatMap(this::findById);
    }

    @Override
    public <S extends ConversationTurnEntity> Flux<S> saveAll(Iterable<S> entities) {
        List<S> list = new ArrayList<>();
        entities.forEach(e -> {
            save(e).block();
            list.add(e);
        });
        return Flux.fromIterable(list);
    }

    @Override
    public <S extends ConversationTurnEntity> Flux<S> saveAll(Publisher<S> entityStream) {
        return Flux.from(entityStream).flatMap(this::save);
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
    public <S extends ConversationTurnEntity, R, P extends Publisher<R>> P findBy(Example<S> example,
            Function<FluentQuery.ReactiveFluentQuery<S>, P> queryFunction) {
        throw new UnsupportedOperationException();
    }
}
