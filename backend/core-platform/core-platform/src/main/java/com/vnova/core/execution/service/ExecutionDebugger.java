package com.vnova.core.execution.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.vnova.core.execution.entity.ExecutionTraceEntity;
import com.vnova.core.execution.model.ExecutionContext;
import com.vnova.core.logging.ExecutionStepLog;
import reactor.core.publisher.Mono;

/**
 * Service for debugging executions using recorded traces.
 * Provides analysis and inspection capabilities for troubleshooting.
 */
@Service
public class ExecutionDebugger {

    private static final Logger logger = LoggerFactory.getLogger(ExecutionDebugger.class);

    private final ExecutionRecorder recorder;
    private final ExecutionReplay replay;

    public ExecutionDebugger(ExecutionRecorder recorder, ExecutionReplay replay) {
        this.recorder = recorder;
        this.replay = replay;
    }

    /**
     * Opens an execution for debugging.
     * Fetches the trace and prepares it for analysis.
     */
    public Mono<ExecutionTraceEntity> openForDebug(String executionId) {

        logger.info("Opening execution for debug: {}", executionId);

        return recorder.getTrace(executionId)
                .doOnNext(trace -> logger.debug(
                        "Found execution trace: {} with {} steps completed",
                        executionId,
                        trace.getCompletedSteps()))
                .doOnError(error -> logger.error("Error opening execution for debug: {}", executionId, error));
    }

    /**
     * Gets detailed step-by-step information for debugging.
     */
    public List<ExecutionStepLog> getStepSequence(String executionId) {

        logger.debug("Fetching step sequence for: {}", executionId);

        return replay.getExecutionSteps(executionId);
    }

    /**
     * Analyzes failure points in an execution.
     * Returns information about failed steps.
     */
    public List<ExecutionStepLog> analyzeFailures(String executionId) {

        logger.info("Analyzing failures for execution: {}", executionId);

        List<ExecutionStepLog> steps = replay.getExecutionSteps(executionId);

        return steps.stream()
                .filter(step -> "FAILED".equals(step.getStatus()))
                .peek(step -> logger.warn(
                        "Failed step detected: {} - {}",
                        step.getStepName(),
                        step.getErrorMessage()))
                .toList();
    }

    /**
     * Gets the execution context at a specific step for point-in-time debugging.
     */
    public ExecutionContext inspectAtStep(ExecutionTraceEntity trace, int stepNumber) {

        logger.debug("Inspecting execution context at step {}", stepNumber);

        return replay.getContextAtStep(trace, stepNumber);
    }

    /**
     * Provides a debugging summary for an execution.
     */
    public String getDebugSummary(ExecutionTraceEntity trace) {

        List<ExecutionStepLog> steps = replay.getExecutionSteps(trace.getExecutionId());

        List<ExecutionStepLog> failures = steps.stream()
                .filter(step -> "FAILED".equals(step.getStatus()))
                .toList();

        long duration = trace.getCompletedAt() != null
                ? trace.getCompletedAt().toEpochMilli() - trace.getStartedAt().toEpochMilli()
                : 0;

        return String.format(
                """
                        EXECUTION DEBUG SUMMARY
                        =======================
                        Execution ID: %s
                        Session ID: %s
                        Status: %s
                        Total Steps: %d
                        Completed: %d
                        Failed: %d
                        Replayed: %s
                        Duration: %d ms

                        Failure Details:
                        %s
                        """,
                trace.getExecutionId(),
                trace.getSessionId(),
                trace.getStatus(),
                trace.getTotalSteps(),
                trace.getCompletedSteps(),
                trace.getFailedSteps(),
                trace.getReplayedAt() != null ? "Yes" : "No",
                duration,
                failures.isEmpty() ? "None"
                        : failures.stream()
                                .map(f -> "  - Step " + f.getStepNumber() + " (" + f.getStepName() + "): "
                                        + f.getErrorMessage())
                                .reduce((a, b) -> a + "\n" + b)
                                .orElse(""));
    }
}
