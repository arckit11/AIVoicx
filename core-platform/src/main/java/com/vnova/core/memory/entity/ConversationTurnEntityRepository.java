package com.vnova.core.memory.entity;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface ConversationTurnEntityRepository extends JpaRepository<ConversationTurnEntity, String> {
    List<ConversationTurnEntity> findByTenantId(String tenantId);
    Optional<ConversationTurnEntity> findByTurnId(String turnId);
}
