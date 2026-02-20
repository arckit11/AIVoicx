package com.vnova.execution.api;

import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import com.vnova.execution.simulator.ActionRouter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/execute")
public class ExecutionController {

    private final ActionRouter actionRouter;

    public ExecutionController(ActionRouter actionRouter) {
        this.actionRouter = actionRouter;
    }

    @PostMapping
    public ResponseEntity<ExecutionResponse> execute(@RequestBody ExecutionRequest request) {
        ExecutionResponse response = actionRouter.route(request);
        return ResponseEntity.ok(response);
    }
}
