package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.MemorySnapshotEntity;
import org.reactivestreams.Publisher;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * Reactive in-memory implementation for testing.
 */
public class InMemoryMemoryRepository implements MemoryRepository {

    private final List<MemorySnapshotEntity> store = new ArrayList<>();

    @Override
    public Mono<MemorySnapshotEntity> findTopBySessionIdOrderByCreatedAtDesc(String sessionId) {
        return Mono.justOrEmpty(store.stream()
                .filter(s -> s.getSessionId() != null && s.getSessionId().equals(sessionId))
                .sorted(Comparator.comparing(MemorySnapshotEntity::getCreatedAt).reversed())
                .findFirst());
    }

    @Override
    public Mono<Void> deleteBySessionId(String sessionId) {
        store.removeIf(s -> s.getSessionId() != null && s.getSessionId().equals(sessionId));
        return Mono.empty();
    }

    @Override
    public <S extends MemorySnapshotEntity> Mono<S> save(S entity) {
        if (entity.getSnapshotId() == null) {
            entity.setSnapshotId(UUID.randomUUID().toString());
        }
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(Instant.now());
        }
        store.add(entity);
        return Mono.just(entity);
    }

    @Override
    public Mono<Long> count() {
        return Mono.just((long) store.size());
    }

    @Override
    public Mono<Void> delete(MemorySnapshotEntity entity) {
        store.remove(entity);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll() {
        store.clear();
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
    public Mono<Void> deleteAllById(Iterable<? extends String> ids) {
        ids.forEach(this::deleteById);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteById(String s) {
        store.removeIf(t -> t.getSnapshotId().equals(s));
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteById(Publisher<String> id) {
        return Mono.from(id).flatMap(this::deleteById);
    }

    @Override
    public Mono<Boolean> existsById(String s) {
        return Mono.just(store.stream().anyMatch(t -> t.getSnapshotId().equals(s)));
    }

    @Override
    public Mono<Boolean> existsById(Publisher<String> id) {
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
    public Flux<MemorySnapshotEntity> findAllById(Iterable<String> strings) {
        return Flux.fromIterable(store);
    }

    @Override
    public Flux<MemorySnapshotEntity> findAllById(Publisher<String> idStream) {
        return Flux.from(idStream).flatMap(this::findById);
    }

    @Override
    public Mono<MemorySnapshotEntity> findById(String s) {
        return Mono.justOrEmpty(store.stream().filter(t -> t.getSnapshotId().equals(s)).findFirst());
    }

    @Override
    public Mono<MemorySnapshotEntity> findById(Publisher<String> id) {
        return Mono.from(id).flatMap(this::findById);
    }

    @Override
    public <S extends MemorySnapshotEntity> Flux<S> saveAll(Iterable<S> entities) {
        List<S> list = new ArrayList<>();
        entities.forEach(e -> {
            save(e).block();
            list.add(e);
        });
        return Flux.fromIterable(list);
    }

    @Override
    public <S extends MemorySnapshotEntity> Flux<S> saveAll(Publisher<S> entityStream) {
        return Flux.from(entityStream).flatMap(this::save);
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
    public <S extends MemorySnapshotEntity, R, P extends Publisher<R>> P findBy(Example<S> example,
            Function<FluentQuery.ReactiveFluentQuery<S>, P> queryFunction) {
        throw new UnsupportedOperationException();
    }
}
