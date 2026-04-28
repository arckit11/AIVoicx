package com.vnova.core.llm.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.llm.LLMAdapter;
import com.vnova.contracts.llm.LLMProvider;
import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.core.execution.entity.ExecutionTraceEntity;
import com.vnova.core.execution.service.ExecutionRecorder;
import com.vnova.core.logging.ExecutionStepLog;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.SessionRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import reactor.core.publisher.Mono;

class DefaultLLMServiceExecutionRecordingTest {

    @Test
    void generateRecordsExecutionStepWithStableExecutionId() {
        LLMAdapter adapter = mock(LLMAdapter.class);
        ExecutionRecorder executionRecorder = mock(ExecutionRecorder.class);
        SessionRepository sessionRepository = mock(SessionRepository.class);
        ObjectMapper objectMapper = new ObjectMapper();
        DefaultLLMService service = new DefaultLLMService(adapter, null, executionRecorder, objectMapper, sessionRepository);

        LLMRequest request = LLMRequest.of("Explain execution tracing");
        UUID sessionId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        request.setSessionId(sessionId.toString());
        request.setTenantId("tenant-abc");

        LLMResponse response = LLMResponse.of("Tracing enabled", "test-model", "GEMINI");
        SessionEntity session = new SessionEntity();
        session.setId(sessionId);
        session.setTenantId(tenantId);
        session.setUserId(userId);

        when(adapter.getProvider()).thenReturn(LLMProvider.GEMINI);
        when(adapter.generateReactive(request)).thenReturn(Mono.just(response));
        when(sessionRepository.findById(sessionId)).thenReturn(Mono.just(session));
        when(executionRecorder.startRecording(
                org.mockito.ArgumentMatchers.anyString(),
                eq(sessionId.toString()),
                eq(tenantId),
                eq(userId)))
                .thenReturn(Mono.just(new ExecutionTraceEntity()));
        when(executionRecorder.recordStepReactive(
                org.mockito.ArgumentMatchers.anyString(),
                eq(sessionId.toString()),
                eq("LLM_ADAPTER"),
                eq(1),
                eq("LLM_GENERATION"),
                eq("SUCCESS"),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                eq(null)))
                .thenReturn(Mono.just(new ExecutionStepLog()));
        when(executionRecorder.completeRecording(
                org.mockito.ArgumentMatchers.anyString(),
                eq(1),
                eq(1),
                eq(0)))
                .thenReturn(Mono.just(new ExecutionTraceEntity()));

        LLMResponse actual = service.generate(request);

        assertEquals("Tracing enabled", actual.getContent());

        ArgumentCaptor<String> executionIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(executionRecorder, atLeastOnce()).recordStepReactive(
                executionIdCaptor.capture(),
                eq(sessionId.toString()),
                eq("LLM_ADAPTER"),
                eq(1),
                eq("LLM_GENERATION"),
                eq("SUCCESS"),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                eq(null));

        String executionId = executionIdCaptor.getValue();
        assertNotNull(executionId);
        assertTrue(executionId.startsWith(sessionId + "_"));
        verify(executionRecorder).startRecording(
                eq(executionId),
                eq(sessionId.toString()),
                eq(tenantId),
                eq(userId));
        verify(executionRecorder).completeRecording(eq(executionId), eq(1), eq(1), eq(0));
    }
}
