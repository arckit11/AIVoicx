package com.vnova.execution.plugin.handler;

import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ActionType;
import com.vnova.execution.plugin.model.ExecutionResponse;

/**
 * Interface for action handlers.
 *
 * Each action type (SEARCH_PRODUCTS, ADD_TO_CART, etc.) has a dedicated handler.
 * Handlers are responsible for executing the business logic for their action.
 *
 * PLUGIN ARCHITECTURE:
 * - Dispatcher discovers handlers via Spring component scan
 * - Creates a map of ActionType -> Handler
 * - Routes actions dynamically without switch-case
 * - Adding new handler = no dispatcher changes needed
 *
 * DESIGN PRINCIPLES:
 * ✓ SINGLE RESPONSIBILITY: Each handler does one thing
 * ✓ PLUGGABLE: Can be swapped with different implementations
 * ✓ STATELESS: No state management in handlers
 * ✓ REUSABLE: Can be used by different callers
 * ✓ DISCOVERABLE: Handlers register themselves via getSupportedAction()
 *
 * STRICT ISOLATION REQUIREMENTS:
 * ✓ NO CROSS-HANDLER CALLS: Handlers MUST NOT call other handlers
 * ✓ NO SHARED STATE: Handlers MUST NOT use static/global variables
 * ✓ NO HANDLER DEPENDENCIES: Handlers MUST NOT depend on each other
 * ✓ SINGLE ACTION RESPONSIBILITY: Each handler handles exactly one ActionType
 * ✓ CONSTRUCTOR INJECTION ONLY: Use constructor for all dependencies
 * ✓ STATELESS INSTANCES: No request-specific data in instance fields
 * ✓ INDEPENDENT TESTABLE: Must be testable without Spring context
 * ✓ ISOLATED LOGGING: Each handler logs its own execution
 *
 * CONTRACT:
 * - Input: Validated ActionExecutionRequest
 * - Output: Response object (Map or custom POJO)
 * - EXCEPTION HANDLING: Handlers should throw appropriate exceptions
 * - SELF-REGISTRATION: Each handler declares what action it handles
 *
 * ISOLATION ENFORCEMENT:
 * - Handlers are discovered by type (List<ActionHandler>)
 * - Handlers are not injected into other handlers
 * - Each handler is a complete, standalone unit
 * - No workflow/orchestration across handlers (future: separate layer)
 *
 * CODE SMELL DETECTION:
 * If you see these, FIX IMMEDIATELY:
 * ❌ static fields/variables in handler
 * ❌ Calls to another handler's methods
 * ❌ Field-based injection (@Autowired on fields)
 * ❌ Shared mutable state across requests
 * ❌ Handler-to-handler @Autowired dependencies
 * ❌ Logic for multiple ActionTypes in one handler
 */
public interface ActionHandler {

    /**
     * Declare which action this handler supports.
     *
     * Used by dispatcher to build handler routing map at startup.
     * Each handler must return a unique ActionType.
     *
     * @return The ActionType this handler supports
     */
    ActionType getSupportedAction();

    /**
     * Handle an action execution request.
     *
     * @param request Validated action execution request
     * @return Response object or Map with result data
     * @throws Exception if handling fails
     */
    ExecutionResponse handle(ActionExecutionRequest request);

}
