package com.vnova.core.application;

import com.vnova.contracts.action.ActionType;
import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.conversation.ConversationResponse;
import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.core.memory.service.MemoryService;
import com.vnova.core.validation.RequestValidator;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

/**
 * Reactive orchestrator — non-blocking coordination of memory, AI, and
 * execution.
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

        public Mono<ConversationResponse> handle(ConversationRequest request) {
                // 1. Validate (Synchronous check within Mono chain)
                return Mono.fromCallable(() -> {
                        requestValidator.validate(request);
                        return true;
                })
                                .then(memoryService.loadSnapshot(request.sessionId()))
                                .flatMap(memory -> aiClient.reason(request, memory))
                                .flatMap(resp -> {
                                        AiResponse aiResponse = (AiResponse) resp;
                                        // 3. Update memory with AI context updates
                                        Map<String, Object> contextUpdates = aiResponse.contextUpdates();
                                        Mono<Void> updateMemMono = (contextUpdates != null && !contextUpdates.isEmpty())
                                                        ? memoryService.updateContext(request.sessionId(),
                                                                        contextUpdates)
                                                        : Mono.empty();

                                        // 4. Handle optional execution
                                        ActionType actionType = aiResponse.actionType();
                                        Map<String, Object> actionPayload = aiResponse.actionPayload();
                                        String aiMessage = aiResponse.message();

                                        if (actionType != null && actionType != ActionType.UNKNOWN) {
                                                ExecutionRequest execReq = new ExecutionRequest(
                                                                request.sessionId(), actionType, actionPayload);

                                                return executionClient.execute(execReq)
                                                                .flatMap(execResult -> {
                                                                        Mono<Void> updateExecMono = (execResult != null
                                                                                        && execResult.success()
                                                                                        && execResult.data() != null)
                                                                                                        ? memoryService.updateContext(
                                                                                                                        request.sessionId(),
                                                                                                                        execResult.data())
                                                                                                        : Mono.empty();

                                                                        return Mono.when(updateMemMono, updateExecMono)
                                                                                        .then(memoryService.saveTurn(
                                                                                                        request.sessionId(),
                                                                                                        request.userMessage(),
                                                                                                        aiMessage))
                                                                                        .then(Mono.just(ConversationResponse
                                                                                                        .success(
                                                                                                                        request.sessionId(),
                                                                                                                        aiMessage,
                                                                                                                        actionType,
                                                                                                                        execResult != null
                                                                                                                                        ? execResult.data()
                                                                                                                                        : actionPayload)));
                                                                });
                                        } else {
                                                // No action to execute
                                                return updateMemMono
                                                                .then(memoryService.saveTurn(request.sessionId(),
                                                                                request.userMessage(),
                                                                                aiMessage))
                                                                .then(Mono.just(ConversationResponse.success(
                                                                                request.sessionId(),
                                                                                aiMessage,
                                                                                actionType,
                                                                                actionPayload)));
                                        }
                                });
        }
}
