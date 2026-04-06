package com.vnova.execution.commerce.handlers;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.core.plugin.PluginResponseBuilder;
import com.vnova.execution.commerce.model.CartRequest;
import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;

/**
 * Execution Layer handler for REMOVE_FROM_CART.
 * 
 * Depends ONLY on CartPlugin interface, not fake implementation.
 * Plugin routing is managed by CartPluginManager based on configuration.
 */
@Component
public class CartRemoveHandler implements PluginActionHandler {

    private final CartPluginManager cartPluginManager;
    private final PluginResponseBuilder responseBuilder;

    public CartRemoveHandler(CartPluginManager cartPluginManager, PluginResponseBuilder responseBuilder) {
        this.cartPluginManager = cartPluginManager;
        this.responseBuilder = responseBuilder;
    }

    @Override
    public PluginAction supportedAction() {
        return PluginAction.CART_REMOVE;
    }

    @Override
    public PluginResponse execute(PluginCommand command) {
        Map<String, Object> payload = command.payload();
        String skuId = payload != null ? (String) payload.getOrDefault("sku_id", "UNKNOWN") : "UNKNOWN";
        String sessionId = payload != null ? (String) payload.getOrDefault("session_id", null) : null;

        CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
        CartResponse cartResponse = cartPlugin.removeFromCart(new CartRequest(sessionId, skuId, null));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sku_id", skuId);
        result.put("session_id", sessionId != null ? sessionId : "default-session");
        result.put("total_items", cartResponse.getTotalItems());
        result.put("message", cartResponse.getMessage());
        result.put("items", cartResponse.getItems());

        return responseBuilder.buildSuccess(command, result);
    }
}
