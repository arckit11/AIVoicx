package com.vnova.execution.handler;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.vnova.execution.action.ActionExecutionRequest;

import lombok.extern.slf4j.Slf4j;

/**
 * Handler for REMOVE_FROM_CART action.
 * 
 * Responsible for processing remove-from-cart requests:
 * - Validates product ID
 * - Removes item from cart in session
 * - Returns updated cart state
 * 
 * STUB IMPLEMENTATION:
 * - Currently returns dummy response
 * - TODO: Integrate with CartService
 * 
 * @see ActionHandler
 */
@Slf4j
@Service
public class RemoveFromCartHandler implements ActionHandler {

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
