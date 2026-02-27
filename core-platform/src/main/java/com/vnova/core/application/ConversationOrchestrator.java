package com.vnova.core.application;

import com.vnova.contracts.action.ActionType;
import com.vnova.contracts.conversation.AiResponse;
import com.vnova.contracts.conversation.ConversationRequest;
import com.vnova.contracts.conversation.ConversationResponse;
import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.memory.MemorySnapshot;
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
                                .flatMap(memory -> aiClient.reason(request, memory)
                                                .map(aiResponse -> new Object[] { memory, aiResponse }))
                                .flatMap(tuple -> {
                                        MemorySnapshot memory = (MemorySnapshot) tuple[0];
                                        AiResponse aiResponse = (AiResponse) tuple[1];
                                        // 3. Save turn first to ensure session exists, then update contexts
                                        String aiMessage = aiResponse.message();
                                        Mono<Void> saveTurnMono = memoryService.saveTurn(
                                                        request.sessionId(),
                                                        request.userMessage(),
                                                        aiMessage);

                                        Map<String, Object> contextUpdates = aiResponse.contextUpdates();
                                        Mono<Void> updateMemMono = Mono.defer(() -> {
                                                if (contextUpdates != null && !contextUpdates.isEmpty()) {
                                                        return memoryService.updateContext(request.sessionId(),
                                                                        contextUpdates);
                                                }
                                                return Mono.empty();
                                        });

                                        Mono<Void> finalUpdateUserMemMono;
                                        if (aiResponse.userContextUpdates() != null
                                                        && !aiResponse.userContextUpdates().isEmpty()
                                                        && memory.sessionContext() != null
                                                        && memory.sessionContext().userId() != null) {
                                                finalUpdateUserMemMono = Mono.fromRunnable(
                                                                () -> memoryService.updateUserMemory(
                                                                                memory.sessionContext().userId(),
                                                                                aiResponse.userContextUpdates()));
                                        } else {
                                                finalUpdateUserMemMono = Mono.empty();
                                        }

                                        // 4. Handle optional execution
                                        ActionType actionType = aiResponse.actionType();
                                        Map<String, Object> actionPayload = aiResponse.actionPayload();

                                        if (actionType != null && actionType != ActionType.UNKNOWN) {
                                                ExecutionRequest execReq = new ExecutionRequest(
                                                                request.sessionId(), actionType, actionPayload);

                                                return executionClient.execute(execReq)
                                                                .flatMap(execResult -> {
                                                                        Mono<Void> updateExecMono = Mono.defer(() -> {
                                                                                if (execResult != null
                                                                                                && execResult.success()
                                                                                                && execResult.data() != null) {
                                                                                        return memoryService
                                                                                                        .updateContext(request
                                                                                                                        .sessionId(),
                                                                                                                        execResult.data());
                                                                                }
                                                                                return Mono.empty();
                                                                        });

                                                                        return saveTurnMono
                                                                                        .then(updateMemMono)
                                                                                        .then(updateExecMono)
                                                                                        .then(finalUpdateUserMemMono)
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
                                                return saveTurnMono
                                                                .then(updateMemMono)
                                                                .then(finalUpdateUserMemMono)
                                                                .then(Mono.just(ConversationResponse.success(
                                                                                request.sessionId(),
                                                                                aiMessage,
                                                                                null,
                                                                                null)));
                                        }
                                });
        }
}
