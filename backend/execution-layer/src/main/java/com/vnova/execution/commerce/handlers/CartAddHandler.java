package com.vnova.execution.commerce.handlers;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.core.plugin.PluginResponseBuilder;
import com.vnova.execution.commerce.model.CartRequest;
import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Execution Layer handler for CART_ADD.
 * 
 * Depends ONLY on CartPlugin interface, not fake implementation.
 * Plugin routing is managed by CartPluginManager based on configuration.
 */
@Component
public class CartAddHandler implements PluginActionHandler {

    private final CartPluginManager cartPluginManager;
    private final PluginResponseBuilder responseBuilder;

    public CartAddHandler(CartPluginManager cartPluginManager, PluginResponseBuilder responseBuilder) {
        this.cartPluginManager = cartPluginManager;
        this.responseBuilder = responseBuilder;
    }

    @Override
    public PluginAction supportedAction() {
        return PluginAction.CART_ADD;
    }

    @Override
    public PluginResponse execute(PluginCommand command) {
        Map<String, Object> payload = command.payload();
        String skuId = payload != null ? (String) payload.getOrDefault("sku_id", "UNKNOWN") : "UNKNOWN";
        String sessionId = payload != null ? (String) payload.getOrDefault("session_id", null) : null;
        Object quantityObj = payload != null ? payload.getOrDefault("quantity", 1) : 1;
        int quantity = quantityObj instanceof Number n ? n.intValue() : 1;

        CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
        CartResponse cartResponse = cartPlugin.addToCart(new CartRequest(sessionId, skuId, quantity));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sku_id", skuId);
        result.put("session_id", sessionId != null ? sessionId : "default-session");
        result.put("quantity", quantity);
        result.put("total_items", cartResponse.getTotalItems());
        result.put("message", cartResponse.getMessage());
        result.put("items", cartResponse.getItems());

        return responseBuilder.buildSuccess(command, result);
    }
}
