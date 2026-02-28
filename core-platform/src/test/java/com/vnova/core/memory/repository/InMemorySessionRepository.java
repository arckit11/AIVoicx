package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.SessionEntity;
import org.reactivestreams.Publisher;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reactive in-memory implementation for testing.
 */
public class InMemorySessionRepository implements SessionRepository {

    private final List<SessionEntity> store = new ArrayList<>();

    @Override
    public Mono<SessionEntity> findBySessionId(String sessionId) {
        return Mono.justOrEmpty(store.stream()
                .filter(s -> s.getSessionId() != null && s.getSessionId().equals(sessionId))
                .findFirst());
    }

    @Override
    public Flux<String> findExpiredSessionIdsByTenantId(String tenantId, Instant threshold) {
        return Flux.fromIterable(store.stream()
                .filter(s -> s.getTenantId() != null && s.getTenantId().equals(tenantId))
                .filter(s -> s.getLastActiveAt() != null && s.getLastActiveAt().isBefore(threshold))
                .map(SessionEntity::getSessionId)
                .collect(Collectors.toList()));
    }

    @Override
    public Mono<Void> deleteBySessionId(String sessionId) {
        store.removeIf(s -> s.getSessionId() != null && s.getSessionId().equals(sessionId));
        return Mono.empty();
    }

    @Override
    public <S extends SessionEntity> Mono<S> save(S entity) {
        store.removeIf(s -> s.getSessionId() != null && s.getSessionId().equals(entity.getSessionId()));
        store.add(entity);
        return Mono.just(entity);
    }

    @Override
    public Mono<Long> count() {
        return Mono.just((long) store.size());
    }

    @Override
    public Mono<Void> delete(SessionEntity entity) {
        store.remove(entity);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll() {
        store.clear();
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll(Iterable<? extends SessionEntity> entities) {
        entities.forEach(store::remove);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteAll(Publisher<? extends SessionEntity> entityStream) {
        return Flux.from(entityStream).flatMap(this::delete).then();
    }

    @Override
    public Mono<Void> deleteAllById(Iterable<? extends String> ids) {
        ids.forEach(this::deleteById);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteById(String s) {
        store.removeIf(t -> t.getSessionId() != null && t.getSessionId().equals(s));
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteById(Publisher<String> id) {
        return Mono.from(id).flatMap(this::deleteById);
    }

    @Override
    public Mono<Boolean> existsById(String s) {
        return Mono.just(store.stream().anyMatch(t -> t.getSessionId() != null && t.getSessionId().equals(s)));
    }

    @Override
    public Mono<Boolean> existsById(Publisher<String> id) {
        return Mono.from(id).flatMap(this::existsById);
    }

    @Override
    public Flux<SessionEntity> findAll() {
        return Flux.fromIterable(store);
    }

    @Override
    public Flux<SessionEntity> findAll(Sort sort) {
        return Flux.fromIterable(store);
    }

    @Override
    public Flux<SessionEntity> findAllById(Iterable<String> strings) {
        return Flux.fromIterable(store);
    }

    @Override
    public Flux<SessionEntity> findAllById(Publisher<String> idStream) {
        return Flux.from(idStream).flatMap(this::findById);
    }

    @Override
    public Mono<SessionEntity> findById(String s) {
        return findBySessionId(s);
    }

    @Override
    public Mono<SessionEntity> findById(Publisher<String> id) {
        return Mono.from(id).flatMap(this::findById);
    }

    @Override
    public <S extends SessionEntity> Flux<S> saveAll(Iterable<S> entities) {
        List<S> list = new ArrayList<>();
        entities.forEach(e -> {
            save(e).block();
            list.add(e);
        });
        return Flux.fromIterable(list);
    }

    @Override
    public <S extends SessionEntity> Flux<S> saveAll(Publisher<S> entityStream) {
        return Flux.from(entityStream).flatMap(this::save);
    }

    @Override
    public <S extends SessionEntity> Mono<S> findOne(Example<S> example) {
        return Mono.empty();
    }

    @Override
    public <S extends SessionEntity> Flux<S> findAll(Example<S> example) {
        return Flux.empty();
    }

    @Override
    public <S extends SessionEntity> Flux<S> findAll(Example<S> example, Sort sort) {
        return Flux.empty();
    }

    @Override
    public <S extends SessionEntity> Mono<Long> count(Example<S> example) {
        return Mono.just(0L);
    }

    @Override
    public <S extends SessionEntity> Mono<Boolean> exists(Example<S> example) {
        return Mono.just(false);
    }

    @Override
    public <S extends SessionEntity, R, P extends Publisher<R>> P findBy(Example<S> example,
            Function<FluentQuery.ReactiveFluentQuery<S>, P> queryFunction) {
        throw new UnsupportedOperationException();
    }
}
