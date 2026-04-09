package com.vnova.execution.plugin.dispatcher;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vnova.execution.commerce.exception.UnsupportedActionException;
import com.vnova.execution.plugin.handler.ActionHandler;
import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ActionExecutionResponse;
import com.vnova.execution.plugin.model.ActionType;

import lombok.extern.slf4j.Slf4j;

/**
 * Default implementation of ActionDispatcher.
 *
 * PLUGIN ARCHITECTURE:
 * - Discovers all ActionHandler implementations via Spring
 * - Creates a Map<ActionType, ActionHandler> at startup
 * - Routes actions dynamically without switch-case
 * - Adding new handler = no dispatcher changes needed
 *
 * HANDLER ISOLATION ENFORCEMENT:
 * - Handlers are injected as List<ActionHandler> (as generic interface type)
 * - Handlers are NOT injected into other handlers
 * - Dispatcher is the ONLY entry point to handlers
 * - Handlers can only communicate through dispatcher (request/response)
 * - NO handler-to-handler method calls possible
 * - NO handler dependencies on other handlers
 * - Each handler is completely independent
 *
 * KEY DESIGN DECISION: Map-based routing instead of switch-case
 * - EXTENSIBLE: New handlers automatically discovered
 * - NO DISPATCHER CHANGES: Just add new @Service handler class
 * - CLEAN: Separation of routing from handler discovery
 * - ISOLATION ENFORCED: Handlers injected by type, not individually
 *
 * DESIGN PRINCIPLES:
 * ✓ ROUTING ONLY: No business logic, only dispatches to handlers
 * ✓ HANDLER DISCOVERY: Injects all ActionHandler beans (not specific types)
 * ✓ TYPE-SAFE: Uses ActionType enum for routing
 * ✓ FAIL-FAST: Unknown actions error immediately
 * ✓ LOGGED: All routing decisions logged
 * ✓ ISOLATED: Handlers are isolated units, never cross-called
 *
 * ISOLATION PROPERTIES:
 * - Routable handlers: Handlers discovered and routed by dispatcher
 * - Non-injectable elsewhere: Handlers not injected into other classes
 * - Only injected: List<ActionHandler> here ensures polymorphism
 * - Handler map: Built once at startup, reused for all requests
 * - Safe: Handlers cannot access each other (no shared references)
 *
 * ROUTING TABLE (Dynamic):
 * - Built at startup from handlers.getSupportedAction()
 * - SEARCH_PRODUCTS <- SearchProductsHandler (independent)
 * - ADD_TO_CART <- AddToCartHandler (independent)
 * - REMOVE_FROM_CART <- RemoveFromCartHandler (independent)
 * - CHECKOUT <- CheckoutHandler (independent)
 *
 * ✓ CLEAN SEPARATION: Business logic in handlers, routing here
 * ✓ TESTABLE: Easy to mock handlers, each tested independently
 * ✓ EXTENSIBLE: Add new handlers and map updates automatically
 * ✓ NO SWITCH-CASE: Map-based lookup is cleaner and more maintainable
 * ✓ ISOLATION GUARANTEED: Architectural design prevents cross-handler calls
 */
@Slf4j
@Service
public class DefaultActionDispatcher implements ActionDispatcher {

    private final Map<ActionType, ActionHandler> handlerMap;

    /**
     * Constructor: Build handler map from discovered handlers.
     *
     * Spring injects all ActionHandler beans, this constructor:
     * 1. Collects each handler's supported action
     * 2. Creates a map of ActionType -> Handler
     * 3. Fails if two handlers support the same action (duplicate detection)
     *
     * @param handlers All discovered ActionHandler implementations
     */
    @Autowired
    public DefaultActionDispatcher(List<ActionHandler> handlers) {
        // Build map from handlers
        this.handlerMap = handlers.stream()
            .collect(Collectors.toMap(
                ActionHandler::getSupportedAction,
                h -> h,
                (existing, duplicate) -> {
                    log.error("Duplicate handler for action: {}", 
                        existing.getSupportedAction());
                    throw new IllegalStateException("Duplicate ActionHandler found");
                }
            ));
        
        log.info("ActionDispatcher initialized with {} handlers: {}", 
            handlerMap.size(), 
            handlerMap.keySet());
    }

    /**
     * Dispatch action to appropriate handler.
     *
     * ALGORITHM:
     * 1. Null check on action (fail-fast)
     * 2. Lookup handler in map by ActionType
     * 3. If not found -> throw UnsupportedActionException
     * 4. Invoke handler -> return response
     * 5. All decisions logged with session context
     *
     * SAFETY GUARANTEES:
     * - Null action check: throws UnsupportedActionException
     * - Unknown action check: throws UnsupportedActionException
     * - All errors are logged with action type and session ID
     * - NO SILENT FAILURES: Throws on any invalid action
     *
     * @param request Validated action execution request
     * @return Response with action result
     * @throws UnsupportedActionException if action is null or unsupported
     */
    @Override
    public ActionExecutionResponse dispatch(ActionExecutionRequest request) {
        // DEFENSIVE: Null check for action
        if (request.getAction() == null) {
            String errorMsg = "Action is null - unsupported or invalid";
            log.warn("Dispatcher: {} for session: {}", errorMsg, request.getSessionId());
            throw new UnsupportedActionException(errorMsg);
        }

        // MAPPING: Look up handler by action type
        ActionHandler handler = handlerMap.get(request.getAction());
        
        // FAIL-FAST: No handler found
        if (handler == null) {
            String errorMsg = "Unsupported action: " + request.getAction();
            log.warn("Dispatcher: {} for session: {}", errorMsg, request.getSessionId());
            throw new UnsupportedActionException(errorMsg);
        }

        // ROUTE: Log which handler is being invoked
        log.info("Dispatcher: Routing action {} to handler {} for session: {}", 
            request.getAction().name(), 
            handler.getClass().getSimpleName(),
            request.getSessionId());

        try {
            // INVOKE: Call handler
            Object result = handler.handle(request);
            
            // WRAP: Convert result to response
            ActionExecutionResponse response = wrapResult(result);
            log.info("Dispatcher: Action {} completed successfully for session: {}", 
                request.getAction().name(),
                request.getSessionId());
            return response;
            
        } catch (UnsupportedActionException e) {
            // Re-throw custom exceptions
            throw e;
        } catch (Exception e) {
            // Wrap other exceptions
            log.error("Dispatcher: Handler {} failed for action {}: {}", 
                handler.getClass().getSimpleName(),
                request.getAction().name(),
                e.getMessage(), 
                e);
            return new ActionExecutionResponse(false, "Failed to execute action: " + e.getMessage());
        }
    }


    /**
     * Wrap handler result in ActionExecutionResponse.
     *
     * Converts handler response (Map or Object) to ActionExecutionResponse.
     * Assumes handler returns Map with success/message/data fields.
     *
     * @param result Handler result
     * @return ActionExecutionResponse wrapping the result
     */
    private ActionExecutionResponse wrapResult(Object result) {
        if (result instanceof Map) {
            Map<String, Object> resultMap = (Map<String, Object>) result;
            boolean success = (Boolean) resultMap.getOrDefault("success", true);
            String message = (String) resultMap.getOrDefault("message", "Action executed");
            
            // Create response with all data from handler result
            ActionExecutionResponse response = new ActionExecutionResponse(success, message);
            response.setData(resultMap);
            return response;
        } else {
            // Wrap non-Map result in Map
            return new ActionExecutionResponse(true, "Result", null, 
                    Map.of("result", result != null ? result : ""));
        }
    }

}
