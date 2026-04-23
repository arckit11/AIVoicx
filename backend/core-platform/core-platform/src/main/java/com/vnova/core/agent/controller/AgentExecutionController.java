package com.vnova.core.agent.controller;

import com.vnova.core.agent.AgentDescriptor;
import com.vnova.core.agent.AgentRegistry;
import com.vnova.core.agent.dto.AgentExecutionRequest;
import com.vnova.core.agent.dto.AgentExecutionResponse;
import com.vnova.core.agent.service.AgentExecutionService;
import com.vnova.core.api.dto.ApiResponse;
import com.vnova.core.execution.entity.ExecutionTraceEntity;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;
import java.util.List;
import reactor.core.publisher.Mono;

/**
 * Public Developer API to manually trigger Agent Executions and monitor their statuses.
 */
@RestController
@RequestMapping("/v1")
public class AgentExecutionController {

    private final AgentExecutionService agentExecutionService;
    private final AgentRegistry agentRegistry;

    public AgentExecutionController(AgentExecutionService agentExecutionService, AgentRegistry agentRegistry) {
        this.agentExecutionService = agentExecutionService;
        this.agentRegistry = agentRegistry;
    }

    /**
     * Lists centrally registered agent metadata for discovery.
     */
    @GetMapping("/agents")
    public Mono<ResponseEntity<ApiResponse<List<AgentDescriptor>>>> listAgents() {
        return Mono.just(ResponseEntity.ok(ApiResponse.success(agentRegistry.getRegisteredAgents(), UUID.randomUUID())));
    }

    /**
     * Triggers an asynchronous execution of a given agent.
     */
    @PostMapping("/agents/{id}/execute")
    public Mono<ResponseEntity<ApiResponse<AgentExecutionResponse>>> executeAgent(
            @PathVariable("id") String agentId,
            @Valid @RequestBody AgentExecutionRequest request) {
        
        return agentExecutionService.executeAgent(agentId, request)
                .map(resp -> ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success(resp, UUID.randomUUID())));
    }

    /**
     * Retrieves the status of a scheduled or completed agent execution.
     */
    @GetMapping("/executions/{id}")
    public Mono<ResponseEntity<ApiResponse<ExecutionTraceEntity>>> getExecutionStatus(
            @PathVariable("id") String executionId) {
        
        return agentExecutionService.getExecutionStatus(executionId)
                .map(trace -> ResponseEntity.ok(ApiResponse.success(trace, UUID.randomUUID())));
    }
}
