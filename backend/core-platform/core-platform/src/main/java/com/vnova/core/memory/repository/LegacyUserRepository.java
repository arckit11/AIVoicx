package com.vnova.core.memory.repository;

import java.util.UUID;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;

import com.vnova.core.memory.entity.LegacyUserEntity;

@Repository
public interface LegacyUserRepository extends ReactiveCrudRepository<LegacyUserEntity, UUID> {
}
