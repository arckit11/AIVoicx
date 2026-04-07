<<<<<<< HEAD
package com.vnova.core.memory.entity;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface ConversationTurnEntityRepository extends R2dbcRepository<ConversationTurnEntity, UUID> {
    List<ConversationTurnEntity> findByTenantId(UUID tenantId);
}
=======
package com.vnova.core.memory.entity;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import java.util.List;

public interface ConversationTurnEntityRepository extends R2dbcRepository<ConversationTurnEntity, String> {
    List<ConversationTurnEntity> findByTenantId(String tenantId);
}
>>>>>>> dbb3a30f5ad9846c64f73c9f4dd36c9ffcdec6aa
