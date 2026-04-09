package com.vnova.execution.plugin.handler;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ActionType;

import lombok.extern.slf4j.Slf4j;

/**
 * Handler for ADD_TO_CART action.
 *
 * Responsible for processing add-to-cart requests:
 * - Validates product ID and quantity
 * - Adds item to cart in session
 * - Returns updated cart state
 *
 * ISOLATION CHECKLIST:
 * ✅ Single Responsibility: Handles ONLY ADD_TO_CART action
 * ✅ No Cross-Handler Calls: Does NOT call other handlers
 * ✅ No Shared State: Does NOT use static/global variables
 * ✅ Constructor Injection: All dependencies via constructor only
 * ✅ Stateless Instance: No request-specific data in fields
 * ✅ Independent: Can be unit tested without Spring context
 * ✅ Isolated Logging: Logs its own execution with handler name
 *
 * DEPENDENCIES:
 * - Currently: None (stateless stub)
 * - Future: CartService (to manage actual cart state)
 *
 * DESIGN:
 * - @Service: Spring component for dependency injection
 * - @Slf4j: Lombok logging (one logger per handler)
 * - implements ActionHandler: Part of plugin architecture
 *
 * FUTURE INTEGRATION:
 * When adding CartService dependency:
 *
 * private final CartService cartService;
 *
 * public AddToCartHandler(CartService cartService) {
 *     this.cartService = cartService;
 * }
 *
 * Then in handle(): cartService.addItem(productId, quantity, sessionId)
 *
 * STUB IMPLEMENTATION:
 * - Currently returns dummy response
 * - TODO: Integrate with CartService
 *
 * @see ActionHandler Handler contract and isolation requirements
 * @see com.vnova.execution.plugin.model.ActionType ADD_TO_CART action type
 */
@Slf4j
@Service
public class AddToCartHandler implements ActionHandler {

    @Override
    public ActionType getSupportedAction() {
        return ActionType.ADD_TO_CART;
    }

    @Override
    public Object handle(ActionExecutionRequest request) throws Exception {
        log.info("AddToCartHandler: Processing ADD_TO_CART action for session: {}", request.getSessionId());
        
        Map<String, Object> payload = request.getPayload();
        String productId = (String) payload.get("productId");
        Integer quantity = ((Number) payload.get("quantity")).intValue();
        
        log.info("AddToCartHandler: Adding {} units of product {} to cart", quantity, productId);
        
        // STUB: Return dummy response
        // TODO: Integrate with CartService to actually add to cart
        return Map.of(
            "success", true,
            "message", "Item added to cart",
            "product_id", productId,
            "quantity", quantity,
            "session_id", request.getSessionId(),
            "cart_updated", true
        );
    }

}
