package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.reactivestreams.Publisher;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Reactive in-memory implementation for testing.
 */
public class InMemoryConversationRepository implements ConversationRepository {

    private final List<ConversationTurnEntity> store = new CopyOnWriteArrayList<>();

    @Override
    public Flux<ConversationTurnEntity> findByTenantIdAndSessionIdOrderByCreatedAtAsc(String tenantId,
            String sessionId) {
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
    public Mono<Void> deleteByTenantIdAndSessionId(String tenantId, String sessionId) {
        store.removeIf(t -> t.getSessionId() != null && t.getSessionId().equals(sessionId) &&
                t.getTenantId() != null && t.getTenantId().equals(tenantId));
        return Mono.empty();
    }

    @Override
    public <S extends ConversationTurnEntity> Mono<S> save(S entity) {
        if (entity.getTurnId() == null) {
            entity.setTurnId(UUID.randomUUID().toString());
        }
        store.add(entity);
        return Mono.just(entity);
    }

    @Override
    public Mono<Long> count() {
        return Mono.just((long) store.size());
    }

    @Override
    public Mono<Void> delete(ConversationTurnEntity entity) {
        store.remove(entity);
        return Mono.empty();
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
        return Flux.from(entityStream).flatMap(this::delete).then();
    }

    @Override
    public Mono<Void> deleteAllById(Iterable<? extends String> ids) {
        ids.forEach(this::deleteById);
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteById(String s) {
        store.removeIf(t -> t.getTurnId().equals(s));
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteById(Publisher<String> id) {
        return Mono.from(id).flatMap(this::deleteById);
    }

    @Override
    public Mono<Boolean> existsById(String s) {
        return Mono.just(store.stream().anyMatch(t -> t.getTurnId().equals(s)));
    }

    @Override
    public Mono<Boolean> existsById(Publisher<String> id) {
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
    public Flux<ConversationTurnEntity> findAllById(Iterable<String> ids) {
        List<String> idList = new ArrayList<>();
        ids.forEach(idList::add);
        return Flux.fromIterable(store).filter(t -> idList.contains(t.getTurnId()));
    }

    @Override
    public Flux<ConversationTurnEntity> findAllById(Publisher<String> idStream) {
        return Flux.from(idStream).flatMap(this::findById);
    }

    @Override
    public Mono<ConversationTurnEntity> findById(String s) {
        return Mono.justOrEmpty(store.stream().filter(t -> t.getTurnId().equals(s)).findFirst());
    }

    @Override
    public Mono<ConversationTurnEntity> findById(Publisher<String> id) {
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
