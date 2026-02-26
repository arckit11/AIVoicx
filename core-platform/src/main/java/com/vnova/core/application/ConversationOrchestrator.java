package com.vnova.core.application;

import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.conversation.ConversationResponse;
import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.memory.service.MemoryService;
import com.vnova.core.validation.RequestValidator;
import org.springframework.stereotype.Service;

/**
 * Central orchestrator — ties together memory, AI, execution, and validation.
 */
@Service
public class ConversationOrchestrator {

    private final MemoryService memoryService;
    private final AiClient aiClient;
    private final ExecutionClient executionClient;
    private final RequestValidator requestValidator;

    public ConversationOrchestrator(MemoryService memoryService,
            AiClient aiClient,
            ExecutionClient executionClient,
            RequestValidator requestValidator) {
        this.memoryService = memoryService;
        this.aiClient = aiClient;
        this.executionClient = executionClient;
        this.requestValidator = requestValidator;
    }

    public ConversationResponse handle(ConversationRequest request) {
        // 1. Validate
        requestValidator.validate(request);

        // 2. Load memory
        MemorySnapshot memory = memoryService.loadSnapshot(request.sessionId());

        // 3. Call AI
        AiResponse aiResponse = aiClient.reason(request, memory);

        // 3b. Feed AI-driven context updates back into memory
        if (aiResponse.contextUpdates() != null && !aiResponse.contextUpdates().isEmpty()) {
            memoryService.updateContext(request.sessionId(), aiResponse.contextUpdates());
        }

        // 3c. Update long-term user memory if requested by AI
        if (aiResponse.userContextUpdates() != null && !aiResponse.userContextUpdates().isEmpty()) {
            // userId is available in the memory snapshot's session context
            if (memory.sessionContext() != null && memory.sessionContext().userId() != null) {
                memoryService.updateUserMemory(memory.sessionContext().userId(), aiResponse.userContextUpdates());
            }
        }

        // 4. Execute action (if any)
        ExecutionResponse execResult = null;
        if (aiResponse.actionType() != null
                && aiResponse.actionType() != com.vnova.contracts.action.ActionType.UNKNOWN) {
            ExecutionRequest execReq = new ExecutionRequest(
                    request.sessionId(), aiResponse.actionType(), aiResponse.actionPayload());
            execResult = executionClient.execute(execReq);

            // 4b. Feed execution results back into memory context
            if (execResult != null && execResult.success() && execResult.data() != null) {
                memoryService.updateContext(request.sessionId(), execResult.data());
            }
        }

        // 5. Persist turn
        memoryService.saveTurn(request.sessionId(), request.userMessage(), aiResponse.message(), request.tenantId());

        // 6. Build response
        return ConversationResponse.success(
                request.sessionId(),
                aiResponse.message(),
                aiResponse.actionType(),
                execResult != null ? execResult.data() : aiResponse.actionPayload());
    }
}
