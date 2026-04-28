package com.vnova.core.commerce.plugin;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.agent.AgentIdentifier;
import com.vnova.core.agent.AgentMetadata;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.execution.plugin.PluginResponseBuilder;

/**
 * Deprecated compatibility handler retained during migration.
 */
@Component
@AgentIdentifier("commerce.cart-add-plugin")
@AgentMetadata(
        name = "Cart Add Plugin Agent",
        version = "1.0.0",
        description = "Processes cart add plugin commands and returns a structured cart item confirmation.",
        goal = "Add a requested item to the shopper's cart representation."
)
public class CartAddPluginHandler implements PluginActionHandler {

    private final PluginResponseBuilder responseBuilder;

    public CartAddPluginHandler(PluginResponseBuilder responseBuilder) {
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
        Object quantityObj = payload != null ? payload.getOrDefault("quantity", 1) : 1;
        int quantity = quantityObj instanceof Number n ? n.intValue() : 1;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sku_id", skuId);
        result.put("quantity", quantity);
        result.put("cart_item_id", "CI-" + Math.abs(skuId.hashCode()));
        result.put("message", "Item " + skuId + " (qty " + quantity + ") added to cart");

        return responseBuilder.buildSuccess(command, result);
    }
}
