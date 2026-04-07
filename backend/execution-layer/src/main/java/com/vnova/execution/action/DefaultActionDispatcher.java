package com.vnova.execution.action;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vnova.execution.handler.AddToCartHandler;
import com.vnova.execution.handler.CheckoutHandler;
import com.vnova.execution.handler.RemoveFromCartHandler;
import com.vnova.execution.handler.SearchProductsHandler;

import lombok.extern.slf4j.Slf4j;

/**
 * Default implementation of ActionDispatcher.
 * 
 * Routes actions to appropriate handlers based on action type.
 * 
 * DESIGN PRINCIPLES:
 * ✓ ROUTING ONLY: No business logic, only dispatches to handlers
 * ✓ CONTENT-BASED ROUTING: Routes by action type using switch-case
 * ✓ TYPE-SAFE: Uses ActionType enum for routing
 * ✓ HANDLER INJECTION: All handlers injected via constructor
 * ✓ FAIL-FAST: Unknown actions error immediately
 * 
 * ROUTING TABLE:
 * - SEARCH_PRODUCTS -> SearchProductsHandler
 * - ADD_TO_CART -> AddToCartHandler
 * - REMOVE_FROM_CART -> RemoveFromCartHandler
 * - CHECKOUT -> CheckoutHandler
 * 
 * ✓ CLEAN SEPARATION: Business logic in handlers, routing here
 * ✓ TESTABLE: Easy to mock handlers
 * ✓ EXTENSIBLE: Add new handlers and update routing
 */
@Slf4j
@Service
public class DefaultActionDispatcher implements ActionDispatcher {

    private final AddToCartHandler addToCartHandler;
    private final RemoveFromCartHandler removeFromCartHandler;
    private final SearchProductsHandler searchProductsHandler;
    private final CheckoutHandler checkoutHandler;

    @Autowired
    public DefaultActionDispatcher(
            AddToCartHandler addToCartHandler,
            RemoveFromCartHandler removeFromCartHandler,
            SearchProductsHandler searchProductsHandler,
            CheckoutHandler checkoutHandler) {
        this.addToCartHandler = addToCartHandler;
        this.removeFromCartHandler = removeFromCartHandler;
        this.searchProductsHandler = searchProductsHandler;
        this.checkoutHandler = checkoutHandler;
    }

    /**
     * Dispatch action to appropriate handler.
     * 
     * Routes based on ActionType enum. Each action has a dedicated handler.
     * 
     * CONTRACT:
     * - ROUTING ONLY: No business logic here
     * - Each handler responsible for its action
     * - Handlers return Object (Map or response)
     * - Wrap result in ActionExecutionResponse
     * 
     * @param request Validated action execution request
     * @return Response with action result
     */
    @Override
    public ActionExecutionResponse dispatch(ActionExecutionRequest request) {
        log.info("Dispatcher: Routing action {} to handler", request.getAction().name());

        try {
            Object result;
            
            // Route to appropriate handler based on action type
            switch (request.getAction()) {
                case SEARCH_PRODUCTS:
                    result = searchProductsHandler.handle(request);
                    break;
                case ADD_TO_CART:
                    result = addToCartHandler.handle(request);
                    break;
                case REMOVE_FROM_CART:
                    result = removeFromCartHandler.handle(request);
                    break;
                case CHECKOUT:
                    result = checkoutHandler.handle(request);
                    break;
                default:
                    log.error("Dispatcher: Unknown action type: {}", request.getAction());
                    throw new IllegalArgumentException("Unsupported action: " + request.getAction());
            }
            
            // Wrap handler result in ActionExecutionResponse
            ActionExecutionResponse response = wrapResult(result);
            log.info("Dispatcher: Action {} completed", request.getAction().name());
            return response;
            
        } catch (Exception e) {
            log.error("Dispatcher: Error routing action: {}", e.getMessage(), e);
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


