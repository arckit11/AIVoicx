package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class InMemoryConversationRepository implements ConversationRepository {
    private final Map<String, ConversationTurnEntity> store = new ConcurrentHashMap<>();

    @Override
    public List<ConversationTurnEntity> findBySessionIdOrderByCreatedAtAsc(String sessionId) {
        return store.values().stream()
                .filter(t -> sessionId.equals(t.getSessionId()))
                .sorted(Comparator.comparing(ConversationTurnEntity::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
    }

    @Override
    public List<ConversationTurnEntity> findBySessionIdOrderByCreatedAtAscTurnNumberAsc(String sessionId) {
        return store.values().stream()
                .filter(t -> sessionId.equals(t.getSessionId()))
                .sorted(Comparator
                        .comparing(ConversationTurnEntity::getCreatedAt,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparingInt(ConversationTurnEntity::getTurnNumber))
                .sorted(Comparator.comparing(ConversationTurnEntity::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
    }

    @Override
    public List<ConversationTurnEntity> findBySessionIdOrderByTurnNumberAsc(String sessionId) {
        return store.values().stream()
                .filter(t -> sessionId.equals(t.getSessionId()))
                .sorted(Comparator.comparingInt(ConversationTurnEntity::getTurnNumber))
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Integer> findMaxTurnNumberBySessionId(String sessionId) {
        return store.values().stream()
                .filter(t -> sessionId.equals(t.getSessionId()))
                .map(ConversationTurnEntity::getTurnNumber)
                .max(Integer::compare);
    }

    @Override
    public void deleteBySessionId(String sessionId) {
        store.values().removeIf(t -> sessionId.equals(t.getSessionId()));
    }

    @Override
    public <S extends ConversationTurnEntity> S save(S entity) {
        entity.prePersist();
        store.put(entity.getTurnId(), entity);
        return entity;
    }

    @Override
    public <S extends ConversationTurnEntity> List<S> saveAll(Iterable<S> entities) {
        List<S> results = new ArrayList<>();
        for (S entity : entities) {
            results.add(save(entity));
        }
        for (S entity : entities) { results.add(save(entity)); }
        return results;
    }

    @Override
    public Optional<ConversationTurnEntity> findById(String id) {
        return Optional.ofNullable(id == null ? null : store.get(id));
    }

    @Override
    public boolean existsById(String id) {
        return id != null && store.containsKey(id);
    }

    @Override
    public List<ConversationTurnEntity> findAll() {
        return new ArrayList<>(store.values());
    }
    public List<ConversationTurnEntity> findAll() { return new ArrayList<>(store.values()); }

    @Override
    public List<ConversationTurnEntity> findAllById(Iterable<String> ids) {
        List<ConversationTurnEntity> results = new ArrayList<>();
        for (String id : ids) {
            findById(id).ifPresent(results::add);
        }
        for (String id : ids) { findById(id).ifPresent(results::add); }
        return results;
    }

    @Override
    public long count() {
        return (long) store.size();
    }

    @Override
    public void deleteById(String id) {
        if (id != null)
            store.remove(id);
    }

    @Override
    public void delete(ConversationTurnEntity entity) {
        if (entity != null)
            deleteById(entity.getTurnId());
    }

    @Override
    public void deleteAllById(Iterable<? extends String> ids) {
        ids.forEach(this::deleteById);
    }

    @Override
    public void deleteAll(Iterable<? extends ConversationTurnEntity> entities) {
        entities.forEach(this::delete);
    }

    @Override
    public void deleteAll() {
        store.clear();
    }

    @Override
    public List<ConversationTurnEntity> findAll(Sort sort) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Page<ConversationTurnEntity> findAll(Pageable pageable) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void flush() {
    }

    @Override
    public <S extends ConversationTurnEntity> S saveAndFlush(S entity) {
        return save(entity);
    }

    @Override
    public <S extends ConversationTurnEntity> List<S> saveAllAndFlush(Iterable<S> entities) {
        return saveAll(entities);
    }

    @Override
    public void deleteAllInBatch(Iterable<ConversationTurnEntity> entities) {
        deleteAll(entities);
    }

    @Override
    public void deleteAllByIdInBatch(Iterable<String> ids) {
        deleteAllById(ids);
    }

    @Override
    public void deleteAllInBatch() {
        deleteAll();
    }

    @Override
    public ConversationTurnEntity getOne(String id) {
        return findById(id).orElse(null);
    }

    @Override
    public ConversationTurnEntity getById(String id) {
        return findById(id).orElse(null);
    }

    @Override
    public ConversationTurnEntity getReferenceById(String id) {
        return findById(id).orElse(null);
    }

    @Override
    public <S extends ConversationTurnEntity> Optional<S> findOne(Example<S> example) {
        throw new UnsupportedOperationException();
    }

    @Override
    public <S extends ConversationTurnEntity> List<S> findAll(Example<S> example) {
        throw new UnsupportedOperationException();
    }

    @Override
    public <S extends ConversationTurnEntity> List<S> findAll(Example<S> example, Sort sort) {
        throw new UnsupportedOperationException();
    }

    @Override
    public <S extends ConversationTurnEntity> Page<S> findAll(Example<S> example, Pageable pageable) {
        throw new UnsupportedOperationException();
    }

    @Override
    public <S extends ConversationTurnEntity> long count(Example<S> example) {
        throw new UnsupportedOperationException();
    }

    @Override
    public <S extends ConversationTurnEntity> boolean exists(Example<S> example) {
        throw new UnsupportedOperationException();
    }

    @Override
    public <S extends ConversationTurnEntity, R> R findBy(Example<S> example,
            Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) {
        throw new UnsupportedOperationException();
    }
    public long count() { return (long) store.size(); }

    @Override
    public void deleteById(String id) { if (id != null) store.remove(id); }

    @Override
    public void delete(ConversationTurnEntity entity) { if (entity != null) deleteById(entity.getTurnId()); }

    @Override
    public void deleteAllById(Iterable<? extends String> ids) { ids.forEach(this::deleteById); }

    @Override
    public void deleteAll(Iterable<? extends ConversationTurnEntity> entities) { entities.forEach(this::delete); }

    @Override
    public void deleteAll() { store.clear(); }

    @Override public List<ConversationTurnEntity> findAll(Sort sort) { throw new UnsupportedOperationException(); }
    @Override public Page<ConversationTurnEntity> findAll(Pageable pageable) { throw new UnsupportedOperationException(); }
    @Override public void flush() { }
    @Override public <S extends ConversationTurnEntity> S saveAndFlush(S entity) { return save(entity); }
    @Override public <S extends ConversationTurnEntity> List<S> saveAllAndFlush(Iterable<S> entities) { return saveAll(entities); }
    @Override public void deleteAllInBatch(Iterable<ConversationTurnEntity> entities) { deleteAll(entities); }
    @Override public void deleteAllByIdInBatch(Iterable<String> ids) { deleteAllById(ids); }
    @Override public void deleteAllInBatch() { deleteAll(); }
    @Override public ConversationTurnEntity getOne(String id) { return findById(id).orElse(null); }
    @Override public ConversationTurnEntity getById(String id) { return findById(id).orElse(null); }
    @Override public ConversationTurnEntity getReferenceById(String id) { return findById(id).orElse(null); }
    @Override public <S extends ConversationTurnEntity> Optional<S> findOne(Example<S> example) { throw new UnsupportedOperationException(); }
    @Override public <S extends ConversationTurnEntity> List<S> findAll(Example<S> example) { throw new UnsupportedOperationException(); }
    @Override public <S extends ConversationTurnEntity> List<S> findAll(Example<S> example, Sort sort) { throw new UnsupportedOperationException(); }
    @Override public <S extends ConversationTurnEntity> Page<S> findAll(Example<S> example, Pageable pageable) { throw new UnsupportedOperationException(); }
    @Override public <S extends ConversationTurnEntity> long count(Example<S> example) { throw new UnsupportedOperationException(); }
    @Override public <S extends ConversationTurnEntity> boolean exists(Example<S> example) { throw new UnsupportedOperationException(); }
    @Override public <S extends ConversationTurnEntity, R> R findBy(Example<S> example, Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) { throw new UnsupportedOperationException(); }
}