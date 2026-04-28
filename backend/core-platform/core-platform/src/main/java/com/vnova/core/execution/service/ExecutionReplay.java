package com.vnova.core.execution.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.execution.entity.ExecutionTraceEntity;
import com.vnova.core.execution.model.ExecutionContext;
import com.vnova.core.logging.ExecutionStepLog;
import com.vnova.core.logging.ExecutionStepLogRepository;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Service for replaying and reconstructing execution context from recorded
 * steps.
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

    public ExecutionContext reconstructExecutionContext(ExecutionTraceEntity trace) {
        return reconstructExecutionContextReactive(trace).toFuture().join();
    }

    public Mono<ExecutionContext> reconstructExecutionContextReactive(ExecutionTraceEntity trace) {
        logger.info("Reconstructing execution context for executionId: {}", trace.getExecutionId());

        ExecutionContext context = new ExecutionContext(
                trace.getExecutionId(),
                trace.getSessionId(),
                stringify(trace.getTenantId()),
                stringify(trace.getUserId()));

        return getExecutionStepsReactive(trace.getExecutionId())
                .map(steps -> {
                    logger.debug("Reconstructing {} steps for execution: {}", steps.size(), trace.getExecutionId());
                    for (ExecutionStepLog step : steps) {
                        applyStep(context, step);
                    }
                    logger.info(
                            "Successfully reconstructed execution context with {} variables and {} step results",
                            context.getVariables().size(),
                            context.getStepResults().size());
                    return context;
                });
    }

    public Mono<ExecutionContext> replayExecution(ExecutionTraceEntity trace) {
        logger.info("Starting execution replay for: {}", trace.getExecutionId());

        return reconstructExecutionContextReactive(trace)
                .flatMap(context -> recorder.markAsReplayed(trace.getExecutionId())
                        .doOnNext(replayed -> logger.info(
                                "Execution replay completed for: {}",
                                replayed.getExecutionId()))
                        .map(replayed -> context))
                .doOnError(error -> logger.error(
                        "Error during execution replay: {}",
                        trace.getExecutionId(),
                        error));
    }

    public List<ExecutionStepLog> getExecutionSteps(String executionId) {
        return getExecutionStepsReactive(executionId).toFuture().join();
    }

    public Mono<List<ExecutionStepLog>> getExecutionStepsReactive(String executionId) {
        logger.debug("Fetching execution steps for: {}", executionId);

        return stepRepository.findByExecutionIdOrderByStepNumberAsc(executionId)
                .collectList()
                .onErrorReturn(Collections.emptyList());
    }

    public ExecutionContext getContextAtStep(ExecutionTraceEntity trace, int stepNumber) {
        return getContextAtStepReactive(trace, stepNumber).toFuture().join();
    }

    public Mono<ExecutionContext> getContextAtStepReactive(ExecutionTraceEntity trace, int stepNumber) {
        logger.debug(
                "Reconstructing context up to step {} for execution: {}",
                stepNumber,
                trace.getExecutionId());

        ExecutionContext context = new ExecutionContext(
                trace.getExecutionId(),
                trace.getSessionId(),
                stringify(trace.getTenantId()),
                stringify(trace.getUserId()));

        return getExecutionStepsReactive(trace.getExecutionId())
                .map(allSteps -> {
                    for (ExecutionStepLog step : allSteps) {
                        if (step.getStepNumber() > stepNumber) {
                            break;
                        }
                        applyStep(context, step);
                    }
                    return context;
                });
    }

    private void applyStep(ExecutionContext context, ExecutionStepLog step) {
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

    private static String stringify(UUID value) {
        return value != null ? value.toString() : null;
    }
}
