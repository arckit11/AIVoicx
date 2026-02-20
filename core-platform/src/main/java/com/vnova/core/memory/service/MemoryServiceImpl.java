package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.repository.ConversationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Default implementation of MemoryService backed by PostgreSQL.
 */
@Service
public class MemoryServiceImpl implements MemoryService {

    private final ConversationRepository conversationRepository;
    private final MemoryAssembler memoryAssembler;

    public MemoryServiceImpl(ConversationRepository conversationRepository,
                              MemoryAssembler memoryAssembler) {
        this.conversationRepository = conversationRepository;
        this.memoryAssembler = memoryAssembler;
    }

    @Override
    public MemorySnapshot loadSnapshot(String sessionId) {
        List<ConversationTurnEntity> turns = conversationRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
        return memoryAssembler.assemble(sessionId, turns);
    }

    @Override
    public void saveTurn(String sessionId, String userMessage, String assistantMessage) {
        ConversationTurnEntity userTurn = new ConversationTurnEntity();
        userTurn.setSessionId(sessionId);
        userTurn.setRole("user");
        userTurn.setContent(userMessage);
        conversationRepository.save(userTurn);

        ConversationTurnEntity assistantTurn = new ConversationTurnEntity();
        assistantTurn.setSessionId(sessionId);
        assistantTurn.setRole("assistant");
        assistantTurn.setContent(assistantMessage);
        conversationRepository.save(assistantTurn);
    }
}
