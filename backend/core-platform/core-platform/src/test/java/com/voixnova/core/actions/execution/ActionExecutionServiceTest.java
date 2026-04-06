package com.voixnova.core.actions.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.agent.AgentExecutionProperties;
import com.vnova.core.agent.AgentExecutionRunner;
import com.vnova.core.agent.AgentExecutionState;
import com.vnova.core.execution.service.ExecutionRecorder;
import com.vnova.core.logging.ExecutionStepLog;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionExecutionResponse;
import com.voixnova.core.actions.dto.ActionExecutionStatus;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.handler.ActionHandler;
import com.voixnova.core.actions.schema.ActionPayloadSchemaRegistry;
import com.voixnova.core.actions.validation.ActionPayloadValidationService;
import com.voixnova.core.actions.validation.ActionValidationService;

class ActionExecutionServiceTest {

    private AtomicBoolean executed;
    private ActionExecutionService service;
    private ExecutionRecorder executionRecorder;

    @BeforeEach
    void setUp() {
        executed = new AtomicBoolean(false);
        executionRecorder = mock(ExecutionRecorder.class);
        when(executionRecorder.recordStep(
                anyString(),
                anyString(),
                anyString(),
                anyInt(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString())).thenReturn(mock(ExecutionStepLog.class));

        ActionHandler orderStatusHandler = new ActionHandler() {
            @Override
            public boolean supports(ActionType actionType) {
                return actionType == ActionType.ORDER_STATUS;
            }

            @Override
            public Object handle(ActionRequest request) {
                executed.set(true);
                return request.getPayload().get("order_id");
            }
        };

        service = new ActionExecutionService(
                new ActionValidationService(),
                new ActionPayloadValidationService(new ActionPayloadSchemaRegistry()),
                new ActionResponseBuilder(new ObjectMapper()),
                List.of(orderStatusHandler),
                executionRecorder,
                new ObjectMapper(),
                Validation.buildDefaultValidatorFactory().getValidator(),
                runnerWithTimeout(10_000));
    }

    @Test
    void executePipeline_runsHandlerForValidSchema() {
        ActionRequest request = new ActionRequest();
        request.setAction(ActionType.ORDER_STATUS.name());
        request.setPayload(Map.of("order_id", "ORD-1"));

        ActionExecutionResponse result = service.executePipeline(request);

        assertEquals(ActionExecutionStatus.SUCCESS, result.status());
        assertEquals(ActionType.ORDER_STATUS, result.action());
        assertEquals("ORD-1", result.data().get("value"));
        assertTrue(executed.get());
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(1),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.INIT.name()),
                anyString(),
                anyString(),
                eq(null));
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(2),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.RUNNING.name()),
                anyString(),
                anyString(),
                eq(null));
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(3),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.COMPLETED.name()),
                anyString(),
                anyString(),
                eq(null));
    }

    @Test
    void executePipeline_rejectsMissingSchemaFieldsBeforeExecution() {
        ActionRequest request = new ActionRequest();
        request.setAction(ActionType.ORDER_STATUS.name());
        request.setPayload(Map.of());

        ActionExecutionResponse response = service.executePipeline(request);

        assertEquals(ActionExecutionStatus.FAILURE, response.status());
        assertEquals(ActionType.ORDER_STATUS, response.action());
        assertEquals("MISSING_PARAMETER", response.errorCode());
        assertEquals("Missing required fields: [order_id]", response.errorMessage());
        assertTrue(!executed.get());
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(1),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.INIT.name()),
                anyString(),
                anyString(),
                eq(null));
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(3),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.FAILED.name()),
                anyString(),
                anyString(),
                eq("Missing required fields: [order_id]"));
    }

    @Test
    void executePipeline_rejectsWrongSchemaTypeBeforeExecution() {
        ActionRequest request = new ActionRequest();
        request.setAction(ActionType.ORDER_STATUS.name());
        request.setPayload(Map.of("order_id", 42));

        ActionExecutionResponse response = service.executePipeline(request);

        assertEquals(ActionExecutionStatus.FAILURE, response.status());
        assertEquals(ActionType.ORDER_STATUS, response.action());
        assertEquals("INVALID_PARAMETER_TYPE", response.errorCode());
        assertEquals("Parameter 'order_id' expected type 'String' but got 'Integer'", response.errorMessage());
        assertTrue(!executed.get());
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(1),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.INIT.name()),
                anyString(),
                anyString(),
                eq(null));
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(3),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.FAILED.name()),
                anyString(),
                anyString(),
                eq("Parameter 'order_id' expected type 'String' but got 'Integer'"));
    }

    @Test
    void executePipeline_wrapsHandlerFailuresInStructuredFailureResponse() {
        ActionHandler failingHandler = new ActionHandler() {
            @Override
            public boolean supports(ActionType actionType) {
                return actionType == ActionType.ORDER_STATUS;
            }

            @Override
            public Object handle(ActionRequest request) {
                throw new IllegalStateException("downstream failed");
            }
        };

        service = new ActionExecutionService(
                new ActionValidationService(),
                new ActionPayloadValidationService(new ActionPayloadSchemaRegistry()),
                new ActionResponseBuilder(new ObjectMapper()),
                List.of(failingHandler),
                executionRecorder,
                new ObjectMapper(),
                Validation.buildDefaultValidatorFactory().getValidator(),
                runnerWithTimeout(10_000));

        ActionRequest request = new ActionRequest();
        request.setAction(ActionType.ORDER_STATUS.name());
        request.setPayload(Map.of("order_id", "ORD-2"));

        ActionExecutionResponse response = service.executePipeline(request);

        assertEquals(ActionExecutionStatus.FAILURE, response.status());
        assertEquals(ActionType.ORDER_STATUS, response.action());
        assertEquals("EXECUTION_ERROR", response.errorCode());
        assertEquals("downstream failed", response.errorMessage());
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(1),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.INIT.name()),
                anyString(),
                anyString(),
                eq(null));
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(2),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.RUNNING.name()),
                anyString(),
                anyString(),
                eq(null));
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(3),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.FAILED.name()),
                anyString(),
                anyString(),
                eq("downstream failed"));
    }

    @Test
    void executePipeline_timesOutLongRunningHandlers() {
        ActionHandler slowHandler = new ActionHandler() {
            @Override
            public boolean supports(ActionType actionType) {
                return actionType == ActionType.ORDER_STATUS;
            }

            @Override
            public Object handle(ActionRequest request) {
                executed.set(true);
                try {
                    Thread.sleep(200);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                return "too-late";
            }
        };

        service = new ActionExecutionService(
                new ActionValidationService(),
                new ActionPayloadValidationService(new ActionPayloadSchemaRegistry()),
                new ActionResponseBuilder(new ObjectMapper()),
                List.of(slowHandler),
                executionRecorder,
                new ObjectMapper(),
                Validation.buildDefaultValidatorFactory().getValidator(),
                runnerWithTimeout(25));

        ActionRequest request = new ActionRequest();
        request.setAction(ActionType.ORDER_STATUS.name());
        request.setPayload(Map.of("order_id", "ORD-3"));

        ActionExecutionResponse response = service.executePipeline(request);

        assertEquals(ActionExecutionStatus.FAILURE, response.status());
        assertEquals(ActionType.ORDER_STATUS, response.action());
        assertEquals("AGENT_TIMEOUT", response.errorCode());
        assertTrue(response.errorMessage().contains("timed out after 25 ms"));
        assertTrue(executed.get());
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(3),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.TIMED_OUT.name()),
                anyString(),
                anyString(),
                eq(response.errorMessage()));
    }

    @Test
    void executePipeline_rejectsNullRequestBeforeInitialization() {
        ActionExecutionResponse response = service.executePipeline(null);

        assertEquals(ActionExecutionStatus.FAILURE, response.status());
        assertEquals("INVALID_REQUEST", response.errorCode());
        assertEquals("request is required", response.errorMessage());
        assertTrue(!executed.get());
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(1),
                eq("INVALID_REQUEST"),
                eq(AgentExecutionState.INIT.name()),
                anyString(),
                anyString(),
                eq(null));
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(3),
                eq("INVALID_REQUEST"),
                eq(AgentExecutionState.FAILED.name()),
                anyString(),
                anyString(),
                eq("request is required"));
    }

    @Test
    void executePipeline_rejectsBlankActionBeforeInitialization() {
        ActionRequest request = new ActionRequest();
        request.setAction(" ");
        request.setPayload(Map.of("order_id", "ORD-1"));

        ActionExecutionResponse response = service.executePipeline(request);

        assertEquals(ActionExecutionStatus.FAILURE, response.status());
        assertEquals("INVALID_REQUEST", response.errorCode());
        assertEquals("action is required", response.errorMessage());
        assertTrue(!executed.get());
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(1),
                eq("INVALID_REQUEST"),
                eq(AgentExecutionState.INIT.name()),
                anyString(),
                anyString(),
                eq(null));
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(3),
                eq("INVALID_REQUEST"),
                eq(AgentExecutionState.FAILED.name()),
                anyString(),
                anyString(),
                eq("action is required"));
    }

    @Test
    void executePipeline_rejectsMissingPayloadBeforeInitialization() {
        ActionRequest request = new ActionRequest();
        request.setAction(ActionType.ORDER_STATUS.name());
        request.setPayload(null);

        ActionExecutionResponse response = service.executePipeline(request);

        assertEquals(ActionExecutionStatus.FAILURE, response.status());
        assertEquals("INVALID_REQUEST", response.errorCode());
        assertEquals("payload is required", response.errorMessage());
        assertTrue(!executed.get());
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(1),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.INIT.name()),
                anyString(),
                anyString(),
                eq(null));
        verify(executionRecorder).recordStep(
                anyString(),
                anyString(),
                anyString(),
                eq(3),
                eq(ActionType.ORDER_STATUS.name()),
                eq(AgentExecutionState.FAILED.name()),
                anyString(),
                anyString(),
                eq("payload is required"));
    }

    private AgentExecutionRunner runnerWithTimeout(long timeoutMs) {
        AgentExecutionProperties properties = new AgentExecutionProperties();
        properties.setExecutionTimeoutMs(timeoutMs);
        return new AgentExecutionRunner(properties);
    }
}
