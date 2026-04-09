package com.vnova.execution.plugin.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.execution.plugin.dispatcher.ActionDispatcher;
import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ExecutionResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

/**
 * REST entry point for action execution requests from Core Platform.
 *
 * ARCHITECTURE:
 * - Layer: Plugin Layer (Execution Layer)
 * - Role: Accept requests, validate input, forward to dispatcher
 * - Constraint: NO BUSINESS LOGIC (pure forwarding)
 *
 * REQUEST FLOW:
 * 1. Core Platform sends POST /execute-action with ActionExecutionRequest
 * 2. Controller validates input via @Valid
 * 3. Invalid requests rejected with 400 BAD REQUEST
 * 4. Valid requests forwarded to ActionDispatcher.dispatch()
 * 5. Response returned to Core Platform
 *
 * ✓ CLEAN SEPARATION: Controller only handles HTTP protocol
 * ✓ INPUT VALIDATION: @Valid ensures all constraints checked
 * ✓ NO BUSINESS LOGIC: Only forwarding to dispatcher
 * ✓ ERROR HANDLING: Global exception handler manages errors
 * ✓ LOGGING: All requests/responses logged for debugging
 */
@Slf4j
@RestController("executionActionExecutionController")
@RequestMapping("/api/execution")
public class ActionExecutionController {

    private final ActionDispatcher actionDispatcher;

    public ActionExecutionController(ActionDispatcher actionDispatcher) {
        this.actionDispatcher = actionDispatcher;
    }

    /**
     * Execute an action.
     *
     * CONTRACT:
     * - INPUT: Valid ActionExecutionRequest (action, payload, sessionId)
    * - VALIDATION: All constraints checked via @Valid
    * - PROCESSING: Forwarded to ActionDispatcher (no business logic here)
    * - OUTPUT: ExecutionResponse with success status
     * - STATUS: 200 OK (success) or 400 BAD REQUEST (validation failed)
     *
        * ERROR HANDLING:
        * - Validation failures: Handled by global exception handler -> 400 BAD REQUEST
        * - Dispatcher failures: Handled by global exception handler
     *
        * @param request Validated action execution request
        * @return Response entity with success status and message
     */
    @PostMapping("/execute-action")
    public ResponseEntity<ExecutionResponse> executeAction(
            @Valid @RequestBody ActionExecutionRequest request,
            HttpServletRequest httpRequest) {

        log.info("Received action execution request: action={}, sessionId={}", 
                 request.getAction(), request.getSessionId());

        httpRequest.setAttribute("sessionId", request.getSessionId());

        // Forward to dispatcher (NO BUSINESS LOGIC HERE)
        ExecutionResponse response = actionDispatcher.dispatch(request);

        log.info("Action execution dispatched successfully: {}", response);
        return ResponseEntity.ok(response);
    }

    /**
     * Health check endpoint.
     *
     * Returns OK if execution layer is running.
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Execution Layer is healthy");
    }

}
