package com.vnova.execution.handler;

import com.vnova.execution.action.ActionExecutionRequest;

/**
 * Interface for action handlers.
 * 
 * Each action type (SEARCH_PRODUCTS, ADD_TO_CART, etc.) has a dedicated handler.
 * Handlers are responsible for executing the business logic for their action.
 * 
 * DESIGN PRINCIPLES:
 * ✓ SINGLE RESPONSIBILITY: Each handler does one thing
 * ✓ PLUGGABLE: Can be swapped with different implementations
 * ✓ STATELESS: No state management in handlers
 * ✓ REUSABLE: Can be used by different callers
 * 
 * CONTRACT:
 * - Input: Validated ActionExecutionRequest
 * - Output: Response object (Map or custom POJO)
 * - EXCEPTION HANDLING: Handlers should throw appropriate exceptions
 */
public interface ActionHandler {

    /**
     * Handle an action execution request.
     * 
     * @param request Validated action execution request
     * @return Response object or Map with result data
     * @throws Exception if handling fails
     */
    Object handle(ActionExecutionRequest request) throws Exception;

}
