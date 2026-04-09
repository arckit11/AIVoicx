package com.voixnova.core.actions.execution;

import java.util.LinkedHashMap;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.dto.ActionExecutionResponse;
import com.voixnova.core.actions.exception.InvalidParameterTypeException;
import com.voixnova.core.actions.exception.InvalidActionException;
import com.voixnova.core.actions.exception.MissingParameterException;
import com.voixnova.core.actions.handler.ActionHandler;
import com.voixnova.core.actions.validation.ActionPayloadValidationService;
import com.voixnova.core.actions.validation.ActionValidationService;
import com.vnova.core.execution.service.ExecutionRecorder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.agent.AgentExecutionRunner;
import com.vnova.core.agent.AgentExecutionState;
import com.vnova.core.agent.AgentExecutionTimeoutException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

/**
 * Service representing the action execution pipeline.
 *
 * <p>Pipeline steps (in order):</p>
 * <ol>
 *   <li>Validate the action string against known {@link ActionType} values</li>
 *   <li>Convert the action string to an {@link ActionType} enum constant</li>
 *   <li>Validate the payload contains all required fields for that action</li>
 *   <li>Proceed with business logic / external API calls via {@link ActionHandler}s</li>
 * </ol>
 *
 * <p>Payload validation is guaranteed to execute <strong>before</strong> any
 * business logic or external API call.</p>
 */
@Service
public class ActionExecutionService {

    private static final Logger log = LoggerFactory.getLogger(ActionExecutionService.class);
    private static final String DEFAULT_AGENT_ID = "platform-executor";
    private static final String DEFAULT_SESSION_PREFIX = "action-session-";
    private static final String DEFAULT_EXECUTION_PREFIX = "action-exec-";
    private static final int ACTION_STEP_NUMBER = 1;

    private final ActionValidationService validationService;
    private final ActionPayloadValidationService payloadValidationService;
    private final ActionResponseBuilder responseBuilder;
    private final List<ActionHandler> actionHandlers;
    private final ExecutionRecorder executionRecorder;
    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final AgentExecutionRunner agentExecutionRunner;

    public ActionExecutionService(ActionValidationService validationService,
                                  ActionPayloadValidationService payloadValidationService,
                                  ActionResponseBuilder responseBuilder,
                                  List<ActionHandler> actionHandlers) {
        this(validationService, payloadValidationService, responseBuilder, actionHandlers, null, new ObjectMapper(),
                Validation.buildDefaultValidatorFactory().getValidator(), defaultAgentExecutionRunner());
    }

    @Autowired
    public ActionExecutionService(ActionValidationService validationService,
                                  ActionPayloadValidationService payloadValidationService,
                                  ActionResponseBuilder responseBuilder,
                                  List<ActionHandler> actionHandlers,
                                  ExecutionRecorder executionRecorder,
                                  ObjectMapper objectMapper,
                                  AgentExecutionRunner agentExecutionRunner) {
        this(validationService, payloadValidationService, responseBuilder, actionHandlers, executionRecorder, objectMapper,
                Validation.buildDefaultValidatorFactory().getValidator(), agentExecutionRunner);
    }

    public ActionExecutionService(ActionValidationService validationService,
                                  ActionPayloadValidationService payloadValidationService,
                                  ActionResponseBuilder responseBuilder,
                                  List<ActionHandler> actionHandlers,
                                  ExecutionRecorder executionRecorder,
                                  ObjectMapper objectMapper,
                                  Validator validator,
                                  AgentExecutionRunner agentExecutionRunner) {
        this.validationService = validationService;
        this.payloadValidationService = payloadValidationService;
        this.responseBuilder = responseBuilder;
        this.actionHandlers = actionHandlers;
        this.executionRecorder = executionRecorder;
        this.objectMapper = objectMapper;
        this.validator = validator;
        this.agentExecutionRunner = agentExecutionRunner;
    }

    ActionExecutionService(ActionValidationService validationService,
                           ActionPayloadValidationService payloadValidationService,
                           ActionResponseBuilder responseBuilder,
                           List<ActionHandler> actionHandlers,
                           ExecutionRecorder executionRecorder,
                           ObjectMapper objectMapper,
                           Validator validator) {
        this(validationService, payloadValidationService, responseBuilder, actionHandlers, executionRecorder, objectMapper,
                validator, defaultAgentExecutionRunner());
    }

    /**
     * Executes the full action pipeline for the given request.
     *
     * @param request the action request to process
     * @return The result of the action handle execution
     * @throws InvalidActionException if the action is not a recognised ActionType, or no handler is found
     * @throws com.voixnova.core.actions.exception.MissingParameterException
     *         if the payload is missing required fields
     */
    public ActionExecutionResponse executePipeline(ActionRequest request) {
        String executionId = resolveExecutionId(request);
        String sessionId = resolveSessionId(request);
        String requestedAction = resolveRequestedAction(request);

        persistExecutionState(
                request,
                executionId,
                sessionId,
                request == null ? null : request.getAgentId(),
                null,
                requestedAction,
                AgentExecutionState.INIT,
                null);

        ActionExecutionResponse invalidRequestResponse = validateRequest(request);
        if (invalidRequestResponse != null) {
            persistExecutionState(
                    request,
                    executionId,
                    sessionId,
                    request == null ? null : request.getAgentId(),
                    null,
                    requestedAction,
                    AgentExecutionState.FAILED,
                    invalidRequestResponse.errorMessage());
            return invalidRequestResponse;
        }

        String action = request.getAction();
        Map<String, Object> payload = request.getPayload();
        log.info("Starting execution pipeline for action: {}", action);

        // 1. Validate the action string
        if (!validationService.isValidAction(action)) {
            log.error("Action validation failed: {} is not a recognized ActionType", action);
            ActionExecutionResponse response = responseBuilder.buildFailure(
                    null,
                    "INVALID_ACTION",
                    "Invalid action requested: " + action);
            persistExecutionState(
                    request,
                    executionId,
                    sessionId,
                    request.getAgentId(),
                    null,
                    requestedAction,
                    AgentExecutionState.FAILED,
                    response.errorMessage());
            return response;
        }

        // 2. Convert to ActionType
        ActionType actionType = ActionType.valueOf(action);
        log.debug("Resolved ActionType: {}", actionType);

        // 3. Validate the payload against the schema
        try {
            payloadValidationService.validatePayload(actionType, payload);
        } catch (MissingParameterException ex) {
            log.warn("Payload validation failed for action={} missingFields={}", actionType, ex.getMissingFields());
            ActionExecutionResponse response = responseBuilder.buildFailure(actionType, "MISSING_PARAMETER", ex.getMessage());
            persistExecutionState(
                    request,
                    executionId,
                    sessionId,
                    request.getAgentId(),
                    null,
                    actionType.name(),
                    AgentExecutionState.FAILED,
                    response.errorMessage());
            return response;
        } catch (InvalidParameterTypeException ex) {
            log.warn("Payload validation failed for action={} parameter={} expectedType={} actualType={}",
                    actionType, ex.getParameterName(), ex.getExpectedType(), ex.getActualType());
            ActionExecutionResponse response = responseBuilder.buildFailure(
                    actionType,
                    "INVALID_PARAMETER_TYPE",
                    ex.getMessage());
            persistExecutionState(
                    request,
                    executionId,
                    sessionId,
                    request.getAgentId(),
                    null,
                    actionType.name(),
                    AgentExecutionState.FAILED,
                    response.errorMessage());
            return response;
        }
        log.debug("Payload validation passed for action: {}", actionType);

        // 4. Proceed with business logic / external API calls
        log.info("All validations passed. Proceeding with execution for: {}", actionType);
        
        ActionHandler matchingHandler = actionHandlers.stream()
                .filter(handler -> handler.supports(request))
                .findFirst()
                .orElse(null);

        if (matchingHandler == null) {
            log.error("No handler found for action: {}", actionType);
            ActionExecutionResponse response = responseBuilder.buildFailure(
                    actionType,
                    "NO_HANDLER",
                    "No handler found for action: " + actionType);
            persistExecutionState(
                    request,
                    executionId,
                    sessionId,
                    request.getAgentId(),
                    null,
                    actionType.name(),
                    AgentExecutionState.FAILED,
                    response.errorMessage());
            return response;
        }

        persistExecutionState(
                request,
                executionId,
                sessionId,
                matchingHandler.agentId(),
                matchingHandler.agentVersion(),
                actionType.name(),
                AgentExecutionState.RUNNING,
                null);

        try {
            Object result = agentExecutionRunner.execute(
                    matchingHandler.agentId(),
                    actionType.name(),
                    () -> matchingHandler.execute(request));
            ActionExecutionResponse response = responseBuilder.buildSuccess(actionType, result);
            persistExecutionState(
                    request,
                    executionId,
                    sessionId,
                    matchingHandler.agentId(),
                    matchingHandler.agentVersion(),
                    actionType.name(),
                    AgentExecutionState.COMPLETED,
                    null);
            return response;
        } catch (AgentExecutionTimeoutException ex) {
            log.warn("Action execution timed out for action={} agent={} reason={}",
                    actionType, matchingHandler.agentId(), ex.getMessage());
            ActionExecutionResponse response = responseBuilder.buildFailure(actionType, "AGENT_TIMEOUT", ex.getMessage());
            persistExecutionState(
                    request,
                    executionId,
                    sessionId,
                    matchingHandler.agentId(),
                    matchingHandler.agentVersion(),
                    actionType.name(),
                    AgentExecutionState.TIMED_OUT,
                    response.errorMessage());
            return response;
        } catch (InvalidActionException ex) {
            log.error("Action execution rejected for action={} reason={}", actionType, ex.getMessage(), ex);
            ActionExecutionResponse response = responseBuilder.buildFailure(actionType, "INVALID_ACTION", ex.getMessage());
            persistExecutionState(
                    request,
                    executionId,
                    sessionId,
                    matchingHandler.agentId(),
                    matchingHandler.agentVersion(),
                    actionType.name(),
                    AgentExecutionState.FAILED,
                    response.errorMessage());
            return response;
        } catch (RuntimeException ex) {
            log.error("Action execution failed for action={} reason={}", actionType, ex.getMessage(), ex);
            ActionExecutionResponse response = responseBuilder.buildFailure(actionType, "EXECUTION_ERROR", ex.getMessage());
            persistExecutionState(
                    request,
                    executionId,
                    sessionId,
                    matchingHandler.agentId(),
                    matchingHandler.agentVersion(),
                    actionType.name(),
                    AgentExecutionState.FAILED,
                    response.errorMessage());
            return response;
        }
    }

    private ActionExecutionResponse validateRequest(ActionRequest request) {
        if (request == null) {
            log.warn("Action execution request validation failed: request is null");
            return responseBuilder.buildFailure(null, "INVALID_REQUEST", "request is required");
        }

        String message = validator.validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .sorted()
                .findFirst()
                .orElse(null);

        if (message == null) {
            return null;
        }

        log.warn("Action execution request validation failed: {}", message);
        return responseBuilder.buildFailure(null, "INVALID_REQUEST", message);
    }

    private void persistExecutionState(
            ActionRequest request,
            String executionId,
            String sessionId,
            String agentId,
            String agentVersion,
            String stepName,
            AgentExecutionState state,
            String errorMessage) {
        if (executionRecorder == null) {
            return;
        }

        try {
            executionRecorder.recordStep(
                    executionId,
                    sessionId,
                    normalizeAgentId(agentId),
                    agentVersion,
                    resolveStepNumber(state),
                    normalizeStepName(stepName),
                    state.name(),
                    serializeRequest(request),
                    serializeStatePayload(stepName, state, errorMessage),
                    errorMessage);
        } catch (RuntimeException ex) {
            log.warn("Failed to persist action execution step for action={} executionId={} sessionId={}",
                    stepName, executionId, sessionId, ex);
        }
    }

    private int resolveStepNumber(AgentExecutionState state) {
        return switch (state) {
            case INIT -> ACTION_STEP_NUMBER;
            case RUNNING -> ACTION_STEP_NUMBER + 1;
            case COMPLETED, FAILED, TIMED_OUT -> ACTION_STEP_NUMBER + 2;
        };
    }

    private static AgentExecutionRunner defaultAgentExecutionRunner() {
        return new AgentExecutionRunner(new com.vnova.core.agent.AgentExecutionProperties());
    }

    private String normalizeStepName(String stepName) {
        return stepName != null && !stepName.isBlank() ? stepName : "UNKNOWN_ACTION";
    }

    private String resolveRequestedAction(ActionRequest request) {
        if (request == null || request.getAction() == null || request.getAction().isBlank()) {
            return "INVALID_REQUEST";
        }
        return request.getAction();
    }

    private String resolveExecutionId(ActionRequest request) {
        if (request != null && request.getExecutionId() != null && !request.getExecutionId().isBlank()) {
            return request.getExecutionId();
        }
        return DEFAULT_EXECUTION_PREFIX + UUID.randomUUID();
    }

    private String resolveSessionId(ActionRequest request) {
        if (request != null && request.getSessionId() != null && !request.getSessionId().isBlank()) {
            return request.getSessionId();
        }
        return DEFAULT_SESSION_PREFIX + UUID.randomUUID();
    }

    private String normalizeAgentId(String agentId) {
        if (agentId == null || agentId.isBlank()) {
            return DEFAULT_AGENT_ID;
        }
        return agentId;
    }

    private String serializeRequest(ActionRequest request) {
        if (request == null) {
            return "{}";
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("action", request.getAction());
        payload.put("payload", request.getPayload());
        payload.put("sessionId", request.getSessionId());
        payload.put("executionId", request.getExecutionId());
        payload.put("agentId", request.getAgentId());
        return serialize(payload);
    }

    private String serializeStatePayload(String action, AgentExecutionState state, String errorMessage) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("action", normalizeStepName(action));
        payload.put("state", state.name());
        payload.put("errorMessage", errorMessage);
        return serialize(payload);
    }

    private String serialize(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            return String.valueOf(payload);
        }
    }
}

