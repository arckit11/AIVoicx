package com.vnova.execution.plugin.handler;

import org.springframework.stereotype.Service;

import com.vnova.execution.plugin.adapter.FakeCommerceAdapter;
import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ActionType;
import com.vnova.execution.plugin.model.ExecutionResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for CHECKOUT action.
 *
 * Responsible for processing checkout requests:
 * - Validates cart contents
 * - Processes payment
 * - Creates order
 * - Returns order confirmation
 *
 * ISOLATION CHECKLIST:
 * ✅ Single Responsibility: Handles ONLY CHECKOUT action
 * ✅ No Cross-Handler Calls: Does NOT call any other handlers
 * ✅ No Shared State: Does NOT use static/global variables
 * ✅ Constructor Injection: All dependencies via constructor only
 * ✅ Stateless Instance: No request-specific data in fields
 * ✅ Independent: Can be unit tested without Spring context
 * ✅ Isolated Logging: Logs its own execution with handler name
 *
 * KEY ISOLATION POINT:
 * - This handler processes a complete checkout
 * - It delegates checkout orchestration to the commerce adapter
 * - Cart state is loaded from the cart plugin, not from another handler
 * - Payment validation and order creation are handled by the configured order plugin
 *
 * DEPENDENCIES:
 * - FakeCommerceAdapter (adapter layer for commerce operations)
 *
 * DESIGN:
 * - @Service: Spring component for dependency injection
 * - @Slf4j: Lombok logging (one logger per handler)
 * - implements ActionHandler: Part of plugin architecture
 *
 * FUTURE INTEGRATION:
 * - Adapter can be swapped to call real commerce APIs
 * - Handler remains unchanged and delegates to adapter
 *
 * @see ActionHandler Handler contract and isolation requirements
 * @see com.vnova.execution.plugin.model.ActionType CHECKOUT action type
 */
@Service
public class CheckoutHandler implements ActionHandler {

    
    private static final Logger log = LoggerFactory.getLogger(CheckoutHandler.class);
private final FakeCommerceAdapter adapter;

    public CheckoutHandler(FakeCommerceAdapter adapter) {
        this.adapter = adapter;
    }

    @Override
    public ActionType getSupportedAction() {
        return ActionType.CHECKOUT;
    }

    @Override
    public ExecutionResponse handle(ActionExecutionRequest request) {
        log.info("CheckoutHandler: Processing CHECKOUT action for session: {}", request.getSessionId());

        return adapter.checkout(request.getPayload(), request.getSessionId());
    }

}
