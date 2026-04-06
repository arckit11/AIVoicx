package com.vnova.core.execution.service;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.execution.entity.ExecutionTraceEntity;
import com.vnova.core.execution.model.ExecutionContext;
import com.vnova.core.logging.ExecutionStepLog;
import com.vnova.core.logging.ExecutionStepLogRepository;

import reactor.core.publisher.Mono;

/**
 * Service for replaying and reconstructing execution context from recorded
 * steps.
 * Enables debugging and analysis of past executions.
 */
@Service
public class ExecutionReplay {

    private static final Logger logger = LoggerFactory.getLogger(ExecutionReplay.class);

    private final ExecutionStepLogRepository stepRepository;
    private final ExecutionRecorder recorder;
    private final ObjectMapper objectMapper;

    public ExecutionReplay(
            ExecutionStepLogRepository stepRepository,
            ExecutionRecorder recorder,
            ObjectMapper objectMapper) {
        this.stepRepository = stepRepository;
        this.recorder = recorder;
        this.objectMapper = objectMapper;
    }

    /**
     * Reconstructs execution context from recorded steps.
     * Replays all steps in order and rebuilds the execution state.
     */
    public ExecutionContext reconstructExecutionContext(ExecutionTraceEntity trace) {

        logger.info("Reconstructing execution context for executionId: {}", trace.getExecutionId());

        ExecutionContext context = new ExecutionContext(
                trace.getExecutionId(),
                trace.getSessionId(),
                stringify(trace.getTenantId()),
                stringify(trace.getUserId()));

        List<ExecutionStepLog> steps = getExecutionSteps(trace.getExecutionId());

        logger.debug("Reconstructing {} steps for execution: {}", steps.size(), trace.getExecutionId());

        for (ExecutionStepLog step : steps) {
            logger.debug(
                    "Replaying step {} ({}): {}",
                    step.getStepNumber(),
                    step.getStepName(),
                    step.getStatus());

            try {
                if (step.getInputPayload() != null && !step.getInputPayload().isEmpty()) {
                    Object input = objectMapper.readValue(step.getInputPayload(), Object.class);
                    context.setVariable(step.getStepNumber() + "_input_" + step.getStepName(), input);
                }

                if (step.getOutputPayload() != null && !step.getOutputPayload().isEmpty()) {
                    Object output = objectMapper.readValue(step.getOutputPayload(), Object.class);
                    context.recordStepResult(step.getStepNumber(), step.getStepName(), output);
                }

                if ("FAILED".equals(step.getStatus()) && step.getErrorMessage() != null) {
                    context.setVariable(step.getStepNumber() + "_error_" + step.getStepName(),
                            step.getErrorMessage());
                    context.setLastErrorMessage(step.getErrorMessage());
                }

            } catch (Exception e) {
                logger.warn(
                        "Error parsing step payload for step {} ({})",
                        step.getStepNumber(),
                        step.getStepName(),
                        e);
                context.setLastErrorMessage(
                        "Failed to reconstruct step: " + step.getStepName() + ": " + e.getMessage());
            }
        }

        logger.info(
                "Successfully reconstructed execution context with {} variables and {} step results",
                context.getVariables().size(),
                context.getStepResults().size());

        return context;
    }

    /**
     * Replays an execution and marks it for debugging.
     * Returns the reconstructed execution context.
     */
    public Mono<ExecutionContext> replayExecution(ExecutionTraceEntity trace) {

        logger.info("Starting execution replay for: {}", trace.getExecutionId());

        ExecutionContext context = reconstructExecutionContext(trace);

        return recorder.markAsReplayed(trace.getExecutionId())
                .doOnNext(replayed -> logger.info(
                        "Execution replay completed for: {}",
                        replayed.getExecutionId()))
                .map(replayed -> context)
                .doOnError(error -> logger.error(
                        "Error during execution replay: {}",
                        trace.getExecutionId(),
                        error));
    }

    /**
     * Retrieves step-by-step execution details for debugging.
     * Returns list of all recorded steps with their context.
     */
    public List<ExecutionStepLog> getExecutionSteps(String executionId) {

        logger.debug("Fetching execution steps for: {}", executionId);

        return stepRepository.findByExecutionIdOrderByStepNumberAsc(executionId)
                .collectList()
                .onErrorReturn(Collections.emptyList())
                .block();
    }

    /**
     * Gets the execution context at a specific step for inspection.
     * Useful for point-in-time debugging.
     */
    public ExecutionContext getContextAtStep(ExecutionTraceEntity trace, int stepNumber) {

        logger.debug(
                "Reconstructing context up to step {} for execution: {}",
                stepNumber,
                trace.getExecutionId());

        ExecutionContext context = new ExecutionContext(
                trace.getExecutionId(),
                trace.getSessionId(),
                stringify(trace.getTenantId()),
                stringify(trace.getUserId()));

        List<ExecutionStepLog> allSteps = getExecutionSteps(trace.getExecutionId());

        for (ExecutionStepLog step : allSteps) {
            if (step.getStepNumber() > stepNumber) {
                break;
            }

            try {
                if (step.getInputPayload() != null && !step.getInputPayload().isEmpty()) {
                    Object input = objectMapper.readValue(step.getInputPayload(), Object.class);
                    context.setVariable(step.getStepNumber() + "_input_" + step.getStepName(), input);
                }

                if (step.getOutputPayload() != null && !step.getOutputPayload().isEmpty()) {
                    Object output = objectMapper.readValue(step.getOutputPayload(), Object.class);
                    context.recordStepResult(step.getStepNumber(), step.getStepName(), output);
                }

                if ("FAILED".equals(step.getStatus()) && step.getErrorMessage() != null) {
                    context.setVariable(step.getStepNumber() + "_error_" + step.getStepName(),
                            step.getErrorMessage());
                    context.setLastErrorMessage(step.getErrorMessage());
                }

            } catch (Exception e) {
                logger.warn("Error parsing payload for step {}: {}", step.getStepNumber(), e.getMessage());
            }
        }

        return context;
    }

    private static String stringify(UUID value) {
        return value != null ? value.toString() : null;
    }
}
