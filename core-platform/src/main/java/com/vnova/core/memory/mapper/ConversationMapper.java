package com.vnova.core.memory.mapper;

import com.vnova.core.domain.ConversationState;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Maps between JPA entities and domain models.
 */
@Component
public class ConversationMapper {

    public ConversationState toDomain(String sessionId, List<ConversationTurnEntity> entities) {
        ConversationState state = new ConversationState(sessionId);
        for (ConversationTurnEntity entity : entities) {
            state.addTurn(entity.getRole(), entity.getContent());
        }
        return state;
    }

    public ConversationTurnEntity toEntity(String sessionId, String role, String content) {
        String tenantId = TenantContextHolder.getTenantId();
        ConversationTurnEntity entity = new ConversationTurnEntity();
        entity.setTenantId(tenantId);
        entity.setSessionId(sessionId);
        entity.setRole(role);
        entity.setContent(content);
        return entity;
    }
}
