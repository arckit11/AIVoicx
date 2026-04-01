package com.vnova.core.execution.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vnova.core.execution.entity.ExecutionTraceEntity;
import com.vnova.core.execution.repository.ExecutionTraceRepository;
import com.vnova.core.logging.ExecutionStepLog;
import com.vnova.core.logging.ExecutionStepLogger;

import reactor.core.publisher.Mono;

class ExecutionRecorderTest {

    @Test
    void recordStepPersistsExecutionStep() {
        ExecutionTraceRepository traceRepository = mock(ExecutionTraceRepository.class);
        ExecutionStepLogger stepLogger = mock(ExecutionStepLogger.class);
        ExecutionRecorder recorder = new ExecutionRecorder(traceRepository, stepLogger);

        ExecutionStepLog persisted = new ExecutionStepLog(
                "exec-1",
                "session-1",
                "agent-1",
                1,
                "STEP_A",
                "SUCCESS",
                "{}",
                "{}",
                null);

        when(stepLogger.logStepReactive(any(), any(), any(), any(Integer.class), any(), any(), any(), any(), any()))
                .thenReturn(Mono.just(persisted));

        ExecutionStepLog result = recorder.recordStep(
                "exec-1",
                "session-1",
                "agent-1",
                1,
                "STEP_A",
                "SUCCESS",
                "{}",
                "{}",
                null);

        assertSame(persisted, result);
        verify(stepLogger).logStepReactive(
                "exec-1",
                "session-1",
                "agent-1",
                1,
                "STEP_A",
                "SUCCESS",
                "{}",
                "{}",
                null);
    }

    @Test
    void startRecordingCreatesRecordingTrace() {
        ExecutionTraceRepository traceRepository = mock(ExecutionTraceRepository.class);
        ExecutionStepLogger stepLogger = mock(ExecutionStepLogger.class);
        ExecutionRecorder recorder = new ExecutionRecorder(traceRepository, stepLogger);

        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ExecutionTraceEntity saved = new ExecutionTraceEntity("exec-1", "session-1", tenantId, userId);
        when(traceRepository.save(any(ExecutionTraceEntity.class))).thenReturn(Mono.just(saved));

        ExecutionTraceEntity trace = recorder.startRecording("exec-1", "session-1", tenantId, userId).block();

        assertEquals("exec-1", trace.getExecutionId());
        assertEquals("RECORDING", trace.getStatus());
    }
}
