package com.vnova.core.agent.service;

import com.vnova.core.agent.dto.AgentExecutionRequest;
import com.vnova.core.agent.dto.AgentExecutionResponse;
import com.vnova.core.agent.AgentRegistry;
import com.vnova.core.execution.entity.ExecutionTraceEntity;
import com.vnova.core.execution.repository.ExecutionTraceRepository;
import com.vnova.core.execution.service.ExecutionRecorder;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.authorization.ReactiveTenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.UUID;

/**
 * Service orchestrating Agent Executions.
 * Simulates async agent work while correctly binding to the existing ExecutionRecorder.
 */
@Service
public class AgentExecutionService {

    private static final Logger log = LoggerFactory.getLogger(AgentExecutionService.class);

    private final ExecutionRecorder executionRecorder;
    private final SessionRepository sessionRepository;
    private final ExecutionTraceRepository traceRepository;
    private final AgentRegistry agentRegistry;

    public AgentExecutionService(
            ExecutionRecorder executionRecorder,
            SessionRepository sessionRepository,
            ExecutionTraceRepository traceRepository,
            AgentRegistry agentRegistry) {
        this.executionRecorder = executionRecorder;
        this.sessionRepository = sessionRepository;
        this.traceRepository = traceRepository;
        this.agentRegistry = agentRegistry;
    }

    /**
     * Executes the agent logic asynchronously and immediately returns the executionId.
     * Validates tenant isolation against the session before starting.
     *
     * @param agentId The intended agent ID
     * @param request The explicit parameters
     * @return Mono returning the generated Execution ID
     */
    public Mono<AgentExecutionResponse> executeAgent(String agentId, AgentExecutionRequest request) {
        String agentVersion = agentRegistry.getRequiredDescriptor(agentId).version();
        String executionId = UUID.randomUUID().toString();
        UUID sessionUuid = UUID.fromString(request.sessionId());

        return ReactiveTenantContext.getTenantId()
                .flatMap(tenantIdStr -> {
                    UUID tenantId = UUID.fromString(tenantIdStr);
                    return sessionRepository.findByTenantIdAndId(tenantId, sessionUuid)
                        .switchIfEmpty(Mono.error(new IllegalArgumentException("Session not found or inaccessible")))
                        .flatMap(session -> executionRecorder.startRecording(
                                executionId,
                                request.sessionId(),
                                tenantId,
                                session.getUserId()
                        ));
                })
                .doOnNext(trace -> {
                    // Trigger async background logic to simulate an agent executing
                    simulateAgentExecution(executionId, request.sessionId(), agentId, agentVersion);
                })
                .map(trace -> new AgentExecutionResponse(trace.getExecutionId()));
    }

    public Mono<ExecutionTraceEntity> getExecutionStatus(String executionId) {
        // Find trace by executionId and eagerly validate tenantId matches bounds
        return traceRepository.findByExecutionId(executionId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Execution not found")))
                .flatMap(trace -> ReactiveTenantContext.getTenantId()
                        .flatMap(tenantId -> {
                            UUID authenticatedTenantId = UUID.fromString(tenantId);
                            if (!authenticatedTenantId.equals(trace.getTenantId())) {
                                return Mono.error(new IllegalArgumentException("Execution not found"));
                            }
                            return Mono.just(trace);
                        })
                );
    }

    /**
     * Stub for asynchronous execution. Records fake steps and then completes.
     */
    private void simulateAgentExecution(String executionId, String sessionId, String agentId, String agentVersion) {
        Mono.delay(Duration.ofSeconds(1))
                .flatMap(l -> executionRecorder.recordStepReactive(
                        executionId,
                        sessionId,
                        agentId,
                        agentVersion,
                        1,
                        "Initialize Context",
                        "SUCCESS",
                        "{}",
                        "{\"status\":\"initialized\"}",
                        null
                ))
                .delayElement(Duration.ofSeconds(1))
                .flatMap(step -> executionRecorder.recordStepReactive(
                        executionId,
                        sessionId,
                        agentId,
                        agentVersion,
                        2,
                        "Execute Reasoning",
                        "SUCCESS",
                        "{\"query\":\"intent\"}",
                        "{\"decision\":\"route_to_commerce\"}",
                        null
                ))
                .then(executionRecorder.completeRecording(executionId, 2, 2, 0))
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(
                        completedTrace -> log.info("Async agent execution completed: {}", executionId),
                        error -> log.error("Async agent execution failed: {}", executionId, error)
                );
    }
}
