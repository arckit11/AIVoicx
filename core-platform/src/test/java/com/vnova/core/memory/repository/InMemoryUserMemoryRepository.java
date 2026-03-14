package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.UserMemoryEntity;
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
public class InMemoryUserMemoryRepository implements UserMemoryRepository {
    private final List<UserMemoryEntity> store = new ArrayList<>();

    @Override
    public Mono<UserMemoryEntity> findByTenantIdAndUserIdAndMemoryType(UUID tenantId, UUID userId, String memoryType) {
        return Mono.justOrEmpty(store.stream()
                .filter(e -> e.getTenantId() != null && e.getTenantId().equals(tenantId))
                .filter(e -> e.getUserId() != null && e.getUserId().equals(userId))
                .filter(e -> e.getMemoryType() != null && e.getMemoryType().equals(memoryType))
                .findFirst());
    }

    @Override
    public <S extends UserMemoryEntity> Mono<S> save(S entity) {
        store.add(entity);
        return Mono.just(entity);
    }

    @Override
    public <S extends UserMemoryEntity> Flux<S> saveAll(Iterable<S> entities) {
        entities.forEach(store::add);
        return Flux.fromIterable(entities);
    }

    @Override
    public <S extends UserMemoryEntity> Flux<S> saveAll(Publisher<S> entityStream) {
        return Flux.from(entityStream).flatMap(this::save);
    }

    @Override
    public Mono<UserMemoryEntity> findById(UUID id) {
        return Mono.justOrEmpty(store.stream().filter(e -> e.getId().equals(id)).findFirst());
    }

    @Override
    public Mono<UserMemoryEntity> findById(Publisher<UUID> id) {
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
    public Flux<UserMemoryEntity> findAll() {
        return Flux.fromIterable(store);
    }

    @Override
    public Flux<UserMemoryEntity> findAll(Sort sort) {
        return Flux.fromIterable(store);
    }

    @Override
    public Flux<UserMemoryEntity> findAllById(Iterable<UUID> ids) {
        return Flux.fromIterable(store).filter(e -> {
            for (UUID id : ids) if (e.getId().equals(id)) return true;
            return false;
        });
    }

    @Override
    public Flux<UserMemoryEntity> findAllById(Publisher<UUID> idStream) {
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
    public Mono<Void> delete(UserMemoryEntity entity) {
        store.remove(entity);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAllById(Iterable<? extends UUID> ids) {
        ids.forEach(this::deleteById);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll(Iterable<? extends UserMemoryEntity> entities) {
        entities.forEach(store::remove);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll(Publisher<? extends UserMemoryEntity> entityStream) {
        return Flux.from(entityStream).flatMap(this::delete).then();
    }

    @Override
    public Mono<Void> deleteAll() {
        store.clear();
        return Mono.empty();
    }

    @Override
    public <S extends UserMemoryEntity> Mono<S> findOne(Example<S> example) {
        return Mono.empty();
    }

    @Override
    public <S extends UserMemoryEntity> Flux<S> findAll(Example<S> example) {
        return Flux.empty();
    }

    @Override
    public <S extends UserMemoryEntity> Flux<S> findAll(Example<S> example, Sort sort) {
        return Flux.empty();
    }

    @Override
    public <S extends UserMemoryEntity> Mono<Long> count(Example<S> example) {
        return Mono.just(0L);
    }

    @Override
    public <S extends UserMemoryEntity> Mono<Boolean> exists(Example<S> example) {
        return Mono.just(false);
    }

    @Override
    public <S extends UserMemoryEntity, R, P extends Publisher<R>> P findBy(Example<S> example, Function<FluentQuery.ReactiveFluentQuery<S>, P> queryFunction) {
        return null;
    }
}
