package com.vnova.execution.plugin.handler;

import org.springframework.stereotype.Service;

import com.vnova.execution.plugin.adapter.FakeCommerceAdapter;
import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ActionType;
import com.vnova.execution.plugin.model.ExecutionResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for REMOVE_FROM_CART action.
 *
 * Responsible for processing remove-from-cart requests:
 * - Validates product ID
 * - Removes item from cart in session
 * - Returns updated cart state
 *
 * ISOLATION CHECKLIST:
 * ✅ Single Responsibility: Handles ONLY REMOVE_FROM_CART action
 * ✅ No Cross-Handler Calls: Does NOT call AddToCartHandler or other handlers
 * ✅ No Shared State: Does NOT use static/global variables
 * ✅ Constructor Injection: All dependencies via constructor only
 * ✅ Stateless Instance: No request-specific data in fields
 * ✅ Independent: Can be unit tested without Spring context
 * ✅ Isolated Logging: Logs its own execution with handler name
 *
 * DEPENDENCIES:
 * - FakeCommerceAdapter (adapter layer for commerce operations)
 *
 * DESIGN:
 * - @Service: Spring component for dependency injection
 * - @Slf4j: Lombok logging (one logger per handler)
 * - implements ActionHandler: Part of plugin architecture
 * - Completely independent from AddToCartHandler (different responsibility)
 *
 * FUTURE INTEGRATION:
 * - Adapter can be swapped to call real commerce APIs
 * - Handler remains unchanged and delegates to adapter
 *
 * @see ActionHandler Handler contract and isolation requirements
 * @see com.vnova.execution.plugin.model.ActionType REMOVE_FROM_CART action type
 */
@Service
public class RemoveFromCartHandler implements ActionHandler {

    
    private static final Logger log = LoggerFactory.getLogger(RemoveFromCartHandler.class);
private final FakeCommerceAdapter adapter;

    public RemoveFromCartHandler(FakeCommerceAdapter adapter) {
        this.adapter = adapter;
    }

    @Override
    public ActionType getSupportedAction() {
        return ActionType.REMOVE_FROM_CART;
    }

    @Override
    public ExecutionResponse handle(ActionExecutionRequest request) {
        log.info("RemoveFromCartHandler: Processing REMOVE_FROM_CART action for session: {}", request.getSessionId());

        return adapter.removeFromCart(request.getPayload(), request.getSessionId());
    }

}
