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

        // 4. Execute action (if any)
        ExecutionResponse execResult = null;
        if (aiResponse.actionType() != null
                && aiResponse.actionType() != com.vnova.contracts.action.ActionType.UNKNOWN) {
            ExecutionRequest execReq = new ExecutionRequest(
                    request.sessionId(), aiResponse.actionType(), aiResponse.actionPayload());
            execResult = executionClient.execute(execReq);
        }

        // 5. Persist turn
        memoryService.saveTurn(request.sessionId(), request.userMessage(), aiResponse.message());

        // 6. Build response
        return ConversationResponse.success(
                request.sessionId(),
                aiResponse.message(),
                aiResponse.actionType(),
                execResult != null ? execResult.data() : aiResponse.actionPayload()
        );
    }
}
