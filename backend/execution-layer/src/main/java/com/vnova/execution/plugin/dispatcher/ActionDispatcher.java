package com.vnova.execution.plugin.dispatcher;

import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ExecutionResponse;

/**
 * Action dispatcher interface for the Execution Layer.
 *
 * Receives validated ActionExecutionRequests from ActionExecutionController
 * and dispatches them for processing.
 *
 * DESIGN PRINCIPLES:
 * ✓ NO BUSINESS LOGIC: Only receives and routes requests
 * ✓ SINGLE RESPONSIBILITY: Dispatch only, no processing
 * ✓ PLUGGABLE: Can be swapped with different implementations
 * ✓ STATELESS: No state management, only forwarding
 *
 * NEXT STEPS:
 * - Implement content-based routing (by action type)
 * - Route to specific action handlers
 * - Collect results and return to controller
 */
public interface ActionDispatcher {

    /**
     * Dispatch an action execution request.
     *
     * CONTRACT:
     * - Input: Validated ActionExecutionRequest (action, payload, sessionId guaranteed to be non-empty)
     * - Output: ExecutionResponse with success status and metadata
     * - NO BUSINESS LOGIC: Pure forwarding/routing
     * - SYNCHRONOUS: Returns result immediately
     *
     * @param request Validated action execution request
    * @return Response with success/failure status
     */
    ExecutionResponse dispatch(ActionExecutionRequest request);

}
