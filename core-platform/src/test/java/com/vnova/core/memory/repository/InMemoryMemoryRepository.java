package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.MemorySnapshotEntity;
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
 * In-memory implementation of MemoryRepository for testing isolation.
 */
public class InMemoryMemoryRepository implements MemoryRepository {
    private final List<MemorySnapshotEntity> store = new ArrayList<>();

    @Override
    public Mono<MemorySnapshotEntity> findByIdAndTenantId(UUID id, UUID tenantId) {
        return Mono.justOrEmpty(store.stream()
                .filter(e -> e.getId().equals(id) && e.getTenantId().equals(tenantId))
                .findFirst());
    }

    @Override
    public Flux<MemorySnapshotEntity> findAllByTenantId(UUID tenantId) {
        return Flux.fromIterable(store.stream()
                .filter(e -> e.getTenantId().equals(tenantId))
                .toList());
    }

    @Override
    public Mono<MemorySnapshotEntity> findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(UUID tenantId, UUID sessionId) {
        return Mono.justOrEmpty(store.stream()
                .filter(e -> e.getTenantId().equals(tenantId) && e.getSessionId().equals(sessionId))
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .findFirst());
    }

    @Override
    public Mono<Void> deleteByTenantIdAndSessionId(UUID tenantId, UUID sessionId) {
        store.removeIf(e -> e.getTenantId().equals(tenantId) && e.getSessionId().equals(sessionId));
        return Mono.empty();
    }

    @Override
    public <S extends MemorySnapshotEntity> Mono<S> save(S entity) {
        store.add(entity);
        return Mono.just(entity);
    }

    @Override
    public <S extends MemorySnapshotEntity> Flux<S> saveAll(Iterable<S> entities) {
        entities.forEach(store::add);
        return Flux.fromIterable(entities);
    }

    @Override
    public <S extends MemorySnapshotEntity> Flux<S> saveAll(Publisher<S> entityStream) {
        return Flux.from(entityStream).flatMap(this::save);
    }

    @Override
    public Mono<MemorySnapshotEntity> findById(UUID id) {
        return Mono.justOrEmpty(store.stream().filter(e -> e.getId().equals(id)).findFirst());
    }

    @Override
    public Mono<MemorySnapshotEntity> findById(Publisher<UUID> id) {
        return Mono.from(id).flatMap(this::findById);
    }

    @Override
    public Mono<Boolean> existsById(UUID id) {
        return Mono.just(store.stream().anyMatch(e -> e.getId().equals(id)));
    }

    @Override
    public Mono<Boolean> existsById(Publisher<UUID> id) {
        return Mono.from(id).flatMap(this::existsById);
    }

    @Override
    public Flux<MemorySnapshotEntity> findAll() {
        return Flux.fromIterable(store);
    }

    @Override
    public Flux<MemorySnapshotEntity> findAll(Sort sort) {
        return Flux.fromIterable(store);
    }

    @Override
    public Flux<MemorySnapshotEntity> findAllById(Iterable<UUID> ids) {
        return Flux.fromIterable(store).filter(e -> {
            for (UUID id : ids) if (e.getId().equals(id)) return true;
            return false;
        });
    }

    @Override
    public Flux<MemorySnapshotEntity> findAllById(Publisher<UUID> idStream) {
        return Flux.from(idStream).flatMap(this::findById);
    }

    @Override
    public Mono<Long> count() {
        return Mono.just((long) store.size());
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        store.removeIf(e -> e.getId().equals(id));
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteById(Publisher<UUID> id) {
        return Mono.from(id).flatMap(this::deleteById);
    }

    @Override
    public Mono<Void> delete(MemorySnapshotEntity entity) {
        store.remove(entity);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAllById(Iterable<? extends UUID> ids) {
        ids.forEach(this::deleteById);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll(Iterable<? extends MemorySnapshotEntity> entities) {
        entities.forEach(store::remove);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll(Publisher<? extends MemorySnapshotEntity> entityStream) {
        return Flux.from(entityStream).flatMap(this::delete).then();
    }

    @Override
    public Mono<Void> deleteAll() {
        store.clear();
        return Mono.empty();
    }

    @Override
    public <S extends MemorySnapshotEntity> Mono<S> findOne(Example<S> example) {
        return Mono.empty();
    }

    @Override
    public <S extends MemorySnapshotEntity> Flux<S> findAll(Example<S> example) {
        return Flux.empty();
    }

    @Override
    public <S extends MemorySnapshotEntity> Flux<S> findAll(Example<S> example, Sort sort) {
        return Flux.empty();
    }

    @Override
    public <S extends MemorySnapshotEntity> Mono<Long> count(Example<S> example) {
        return Mono.just(0L);
    }

    @Override
    public <S extends MemorySnapshotEntity> Mono<Boolean> exists(Example<S> example) {
        return Mono.just(false);
    }

    @Override
    public <S extends MemorySnapshotEntity, R, P extends Publisher<R>> P findBy(Example<S> example, Function<FluentQuery.ReactiveFluentQuery<S>, P> queryFunction) {
        return null;
    }
}
