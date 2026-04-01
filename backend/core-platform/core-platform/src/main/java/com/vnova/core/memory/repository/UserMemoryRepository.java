package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.UserMemoryEntity;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Repository interface for managing persistent user-level memory.
 */
@Repository
public interface UserMemoryRepository extends R2dbcRepository<UserMemoryEntity, UUID> {

    Mono<UserMemoryEntity> findByTenantIdAndUserIdAndMemoryType(UUID tenantId, UUID userId, String memoryType);
}
