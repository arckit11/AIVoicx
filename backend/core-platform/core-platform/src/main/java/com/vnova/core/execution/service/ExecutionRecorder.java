package com.vnova.core.execution.service;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vnova.core.execution.entity.ExecutionTraceEntity;
import com.vnova.core.execution.repository.ExecutionTraceRepository;
import com.vnova.core.logging.AuditEventService;
import com.vnova.core.logging.ExecutionStepLog;
import com.vnova.core.logging.ExecutionStepLogger;

import reactor.core.publisher.Mono;

/**
 * Service for recording execution traces and steps.
 * Manages the lifecycle of execution recording from start to completion.
 */
@Service
public class ExecutionRecorder {

    private static final Logger logger = LoggerFactory.getLogger(ExecutionRecorder.class);

    private final ExecutionTraceRepository traceRepository;
    private final ExecutionStepLogger stepLogger;
    private final AuditEventService auditEventService;

    public ExecutionRecorder(
            ExecutionTraceRepository traceRepository,
            ExecutionStepLogger stepLogger) {
        this(traceRepository, stepLogger, null);
    }

    @Autowired
    public ExecutionRecorder(
            ExecutionTraceRepository traceRepository,
            ExecutionStepLogger stepLogger,
            AuditEventService auditEventService) {
        this.traceRepository = traceRepository;
        this.stepLogger = stepLogger;
        this.auditEventService = auditEventService;
    }

    /**
     * Creates a new execution trace record.
     * Called at the start of execution to begin recording.
     */
    public Mono<ExecutionTraceEntity> startRecording(
            String executionId,
            String sessionId,
            UUID tenantId,
            UUID userId) {

        logger.debug("Starting execution recording for executionId: {}", executionId);

        ExecutionTraceEntity trace = new ExecutionTraceEntity(executionId, sessionId, tenantId, userId);
        return traceRepository.save(trace);
    }

    /**
     * Records a single execution step.
     * Steps are recorded sequentially as they execute.
     */
    public ExecutionStepLog recordStep(
            String executionId,
            String sessionId,
            String agentId,
            int stepNumber,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String errorMessage) {
        return recordStepReactive(
                executionId,
                sessionId,
                agentId,
                stepNumber,
                stepName,
                status,
                inputPayload,
                outputPayload,
                errorMessage).block();
    }

    public ExecutionStepLog recordStep(
            String executionId,
            String sessionId,
            String agentId,
            String agentVersion,
            int stepNumber,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String errorMessage) {
        return recordStepReactive(
                executionId,
                sessionId,
                agentId,
                agentVersion,
                stepNumber,
                stepName,
                status,
                inputPayload,
                outputPayload,
                errorMessage).block();
    }

    public Mono<ExecutionStepLog> recordStepReactive(
            String executionId,
            String sessionId,
            String agentId,
            int stepNumber,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String errorMessage) {
        return recordStepReactive(
                executionId,
                sessionId,
                agentId,
                null,
                stepNumber,
                stepName,
                status,
                inputPayload,
                outputPayload,
                errorMessage);
    }

    public Mono<ExecutionStepLog> recordStepReactive(
            String executionId,
            String sessionId,
            String agentId,
            String agentVersion,
            int stepNumber,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String errorMessage) {

        logger.debug(
                "Recording step {} ({}) for execution: {} with status: {}",
                stepNumber,
                stepName,
                executionId,
                status);

        return stepLogger.logStepReactive(
                executionId,
                sessionId,
                agentId,
                agentVersion,
                stepNumber,
                stepName,
                status,
                inputPayload,
                outputPayload,
                errorMessage)
                .flatMap(stepLog -> recordAuditEvent(
                        executionId,
                        sessionId,
                        agentId,
                        agentVersion,
                        stepName,
                        status,
                        inputPayload,
                        outputPayload,
                        errorMessage).thenReturn(stepLog));
    }

    /**
     * Marks an execution as completed.
     * Aggregates step statistics and finalizes the trace.
     */
    public Mono<ExecutionTraceEntity> completeRecording(
            String executionId,
            int totalSteps,
            int completedSteps,
            int failedSteps) {

        logger.debug(
                "Completing execution recording for executionId: {} (total: {}, completed: {}, failed: {})",
                executionId,
                totalSteps,
                completedSteps,
                failedSteps);

        return traceRepository
                .findByExecutionId(executionId)
                .flatMap(trace -> {
                    trace.setStatus("COMPLETED");
                    trace.setTotalSteps(totalSteps);
                    trace.setCompletedSteps(completedSteps);
                    trace.setFailedSteps(failedSteps);
                    trace.setCompletedAt(Instant.now());
                    trace.setUpdatedAt(Instant.now());
                    return traceRepository.save(trace);
                })
                .doOnNext(trace -> logger.info("Execution recording completed for executionId: {}", executionId))
                .doOnError(error -> logger.error(
                        "Error completing execution recording for executionId: {}",
                        executionId,
                        error));
    }

    /**
     * Marks an execution as replayed during debugging.
     * Tracks when executions are replayed for analysis.
     */
    public Mono<ExecutionTraceEntity> markAsReplayed(String executionId) {

        logger.debug("Marking execution as replayed: {}", executionId);

        return traceRepository
                .findByExecutionId(executionId)
                .flatMap(trace -> {
                    trace.setStatus("REPLAYED");
                    trace.setReplayedAt(Instant.now());
                    trace.setUpdatedAt(Instant.now());
                    return traceRepository.save(trace);
                })
                .doOnNext(trace -> logger.info("Execution marked as replayed: {}", executionId))
                .doOnError(
                        error -> logger.error("Error marking execution as replayed: {}", executionId, error));
    }

    /**
     * Retrieves the latest execution trace for a session.
     */
    public Mono<ExecutionTraceEntity> getLatestTrace(String sessionId) {
        return traceRepository.findLatestCompletedTraceBySessionId(sessionId);
    }

    /**
     * Retrieves an execution trace by execution ID.
     */
    public Mono<ExecutionTraceEntity> getTrace(String executionId) {
        return traceRepository.findByExecutionId(executionId);
    }

    private Mono<Void> recordAuditEvent(
            String executionId,
            String sessionId,
            String agentId,
            String agentVersion,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String errorMessage) {
        if (auditEventService == null) {
            return Mono.empty();
        }

        String metadata = errorMessage == null || errorMessage.isBlank()
                ? "stepStatus=" + status
                : "stepStatus=" + status + ", error=" + errorMessage;

        return auditEventService.recordActionEventReactive(
                executionId,
                sessionId,
                agentId,
                agentVersion,
                stepName,
                status,
                inputPayload,
                outputPayload,
                metadata)
                .then();
    }
}
