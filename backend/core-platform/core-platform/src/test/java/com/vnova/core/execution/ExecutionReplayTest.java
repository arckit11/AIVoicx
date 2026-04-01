package com.vnova.core.execution.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.execution.entity.ExecutionTraceEntity;
import com.vnova.core.execution.model.ExecutionContext;
import com.vnova.core.logging.ExecutionStepLog;
import com.vnova.core.logging.ExecutionStepLogRepository;

import reactor.core.publisher.Flux;

class ExecutionReplayTest {

    @Test
    void reconstructExecutionContextIncludesResultsAndFailures() {
        ExecutionStepLogRepository repository = mock(ExecutionStepLogRepository.class);
        ExecutionRecorder recorder = mock(ExecutionRecorder.class);
        ExecutionReplay replay = new ExecutionReplay(repository, recorder, new ObjectMapper());

        ExecutionTraceEntity trace = new ExecutionTraceEntity("exec-1", "session-1", UUID.randomUUID(), UUID.randomUUID());
        ExecutionStepLog success = new ExecutionStepLog(
                "exec-1",
                "session-1",
                "agent-1",
                1,
                "LOAD_CONTEXT",
                "SUCCESS",
                "{\"input\":true}",
                "{\"loaded\":true}",
                null);
        ExecutionStepLog failure = new ExecutionStepLog(
                "exec-1",
                "session-1",
                "agent-1",
                2,
                "CALL_LLM",
                "FAILED",
                "{\"prompt\":\"hi\"}",
                null,
                "timeout");

        when(repository.findByExecutionIdOrderByStepNumberAsc("exec-1"))
                .thenReturn(Flux.fromIterable(List.of(success, failure)));

        ExecutionContext context = replay.reconstructExecutionContext(trace);

        assertEquals("exec-1", context.getExecutionId());
        assertEquals(1, context.getStepResults().size());
        assertTrue(context.getVariables().containsKey("2_error_CALL_LLM"));
        assertEquals("timeout", context.getLastErrorMessage());
    }

    @Test
    void getContextAtStepStopsAtRequestedStep() {
        ExecutionStepLogRepository repository = mock(ExecutionStepLogRepository.class);
        ExecutionRecorder recorder = mock(ExecutionRecorder.class);
        ExecutionReplay replay = new ExecutionReplay(repository, recorder, new ObjectMapper());

        ExecutionTraceEntity trace = new ExecutionTraceEntity("exec-2", "session-2", UUID.randomUUID(), UUID.randomUUID());
        ExecutionStepLog step1 = new ExecutionStepLog("exec-2", "session-2", "agent-1", 1, "STEP_1", "SUCCESS", "{}", "{\"value\":1}", null);
        ExecutionStepLog step2 = new ExecutionStepLog("exec-2", "session-2", "agent-1", 2, "STEP_2", "SUCCESS", "{}", "{\"value\":2}", null);
        ExecutionStepLog step3 = new ExecutionStepLog("exec-2", "session-2", "agent-1", 3, "STEP_3", "SUCCESS", "{}", "{\"value\":3}", null);

        when(repository.findByExecutionIdOrderByStepNumberAsc("exec-2"))
                .thenReturn(Flux.fromIterable(List.of(step1, step2, step3)));

        ExecutionContext context = replay.getContextAtStep(trace, 2);

        assertEquals(2, context.getCurrentStepNumber());
        assertEquals(2, context.getStepResults().size());
    }
}
