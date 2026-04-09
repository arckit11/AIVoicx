package com.vnova.execution.plugin.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.execution.plugin.dispatcher.ActionDispatcher;
import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ActionExecutionResponse;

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

    @Autowired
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
     * - OUTPUT: ActionExecutionResponse with success status
     * - STATUS: 200 OK (success) or 400 BAD REQUEST (validation failed)
     *
     * ERROR HANDLING:
     * - Validation failures: Handled by global exception handler -> 400 BAD REQUEST
     * - Dispatcher failures: Caught and returned in response
     *
     * @param request Validated action execution request
     * @return Response entity with success status and message
     */
    @PostMapping("/execute-action")
    public ResponseEntity<ActionExecutionResponse> executeAction(
            @Valid @RequestBody ActionExecutionRequest request) {

        log.info("Received action execution request: action={}, sessionId={}", 
                 request.getAction(), request.getSessionId());

        try {
            // Forward to dispatcher (NO BUSINESS LOGIC HERE)
            ActionExecutionResponse response = actionDispatcher.dispatch(request);

            log.info("Action execution dispatched successfully: {}", response);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error dispatching action: {}", request.getAction(), e);
            ActionExecutionResponse errorResponse = new ActionExecutionResponse(
                    false,
                    "Error processing action: " + e.getMessage()
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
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
