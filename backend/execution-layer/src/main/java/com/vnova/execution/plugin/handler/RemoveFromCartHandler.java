package com.vnova.execution.plugin.handler;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ActionType;

import lombok.extern.slf4j.Slf4j;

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
 * - Currently: None (stateless stub)
 * - Future: CartService (to manage actual cart state)
 *
 * DESIGN:
 * - @Service: Spring component for dependency injection
 * - @Slf4j: Lombok logging (one logger per handler)
 * - implements ActionHandler: Part of plugin architecture
 * - Completely independent from AddToCartHandler (different responsibility)
 *
 * FUTURE INTEGRATION:
 * When adding CartService dependency:
 *
 * private final CartService cartService;
 *
 * public RemoveFromCartHandler(CartService cartService) {
 *     this.cartService = cartService;
 * }
 *
 * Then in handle(): cartService.removeItem(productId, sessionId)
 *
 * IMPORTANT: Though both use CartService, they remain isolated
 * because they do NOT call each other. Each independently calls
 * its own dependency (CartService).
 *
 * STUB IMPLEMENTATION:
 * - Currently returns dummy response
 * - TODO: Integrate with CartService
 *
 * @see ActionHandler Handler contract and isolation requirements
 * @see com.vnova.execution.plugin.model.ActionType REMOVE_FROM_CART action type
 */
@Slf4j
@Service
public class RemoveFromCartHandler implements ActionHandler {

    @Override
    public ActionType getSupportedAction() {
        return ActionType.REMOVE_FROM_CART;
    }

    @Override
    public Object handle(ActionExecutionRequest request) throws Exception {
        log.info("RemoveFromCartHandler: Processing REMOVE_FROM_CART action for session: {}", request.getSessionId());
        
        Map<String, Object> payload = request.getPayload();
        String productId = (String) payload.get("productId");
        
        log.info("RemoveFromCartHandler: Removing product {} from cart", productId);
        
        // STUB: Return dummy response
        // TODO: Integrate with CartService to actually remove from cart
        return Map.of(
            "success", true,
            "message", "Item removed from cart",
            "product_id", productId,
            "session_id", request.getSessionId(),
            "cart_updated", true
        );
    }

}
