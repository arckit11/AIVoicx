package com.vnova.core.memory.entity;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import java.util.Optional;
import java.util.List;

public interface ConversationTurnEntityRepository extends R2dbcRepository<ConversationTurnEntity, String> {
    List<ConversationTurnEntity> findByTenantId(String tenantId);
    Optional<ConversationTurnEntity> findByTurnId(String turnId);
}
