package com.vnova.core.memory.entity;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface ConversationTurnEntityRepository extends R2dbcRepository<ConversationTurnEntity, UUID> {
    List<ConversationTurnEntity> findByTenantId(UUID tenantId);
}
