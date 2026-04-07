package com.vnova.execution.handler;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.vnova.execution.action.ActionExecutionRequest;

import lombok.extern.slf4j.Slf4j;

/**
 * Handler for ADD_TO_CART action.
 * 
 * Responsible for processing add-to-cart requests:
 * - Validates product ID and quantity
 * - Adds item to cart in session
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
public class AddToCartHandler implements ActionHandler {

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
