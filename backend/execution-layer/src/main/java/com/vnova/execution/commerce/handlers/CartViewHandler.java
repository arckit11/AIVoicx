package com.vnova.execution.commerce.handlers;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.core.plugin.PluginResponseBuilder;
import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Execution Layer handler for CART_VIEW.
 * 
 * Depends ONLY on CartPlugin interface, not fake implementation.
 * Plugin routing is managed by CartPluginManager based on configuration.
 */
@Component
public class CartViewHandler implements PluginActionHandler {

    private final CartPluginManager cartPluginManager;
    private final PluginResponseBuilder responseBuilder;

    public CartViewHandler(CartPluginManager cartPluginManager, PluginResponseBuilder responseBuilder) {
        this.cartPluginManager = cartPluginManager;
        this.responseBuilder = responseBuilder;
    }

    @Override
    public PluginAction supportedAction() {
        return PluginAction.CART_VIEW;
    }

    @Override
    public PluginResponse execute(PluginCommand command) {
        Map<String, Object> payload = command.payload();
        String sessionId = payload != null ? (String) payload.getOrDefault("session_id", "default") : "default";

        CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
        CartResponse cartResponse = cartPlugin.viewCart(sessionId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("session_id", cartResponse.getSessionId());
        result.put("total_items", cartResponse.getTotalItems());
        result.put("items", cartResponse.getItems());

        return responseBuilder.buildSuccess(command, result);
    }
}
