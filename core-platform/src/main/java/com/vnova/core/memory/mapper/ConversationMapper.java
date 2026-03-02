package com.vnova.core.memory.mapper;

import com.vnova.core.domain.ConversationState;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Maps between R2DBC entities and domain models.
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
        ConversationTurnEntity entity = new ConversationTurnEntity();
        entity.setSessionId(UUID.fromString(sessionId));
        entity.setRole(role);
        entity.setContent(content);
        return entity;
    }
}
