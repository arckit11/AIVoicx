package com.vnova.execution.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import com.vnova.execution.simulator.ActionRouter;

@RestController
@RequestMapping("/api/v1/execute")
public class ExecutionController {

    private final ActionRouter actionRouter;

    public ExecutionController(ActionRouter actionRouter) {
        this.actionRouter = actionRouter;
    }

    @PostMapping
    public ResponseEntity<ExecutionResponse> execute(
            @RequestHeader(value = "X-Tenant-Id", required = true) String tenantId,
            @RequestHeader(value = "X-Session-Id", required = true) String sessionId,
            @RequestHeader(value = "Authorization", required = true) String authHeader,
            @RequestBody ExecutionRequest request) {

        // Validate authorization header (Bearer token format)
        if (!authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).build();
        }

        ExecutionResponse response = actionRouter.route(request);
        return ResponseEntity.ok(response);
    }
}
