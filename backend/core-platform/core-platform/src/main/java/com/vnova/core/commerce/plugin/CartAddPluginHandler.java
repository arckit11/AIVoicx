package com.vnova.core.commerce.plugin;

import com.vnova.core.agent.AgentIdentifier;
import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.contracts.plugin.PluginActionHandler;
import com.vnova.execution.plugin.PluginResponseBuilder;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ⚠️ DEPRECATED: This handler is deprecated and should not be used.
 * 
 * Use: com.vnova.execution.commerce.handlers.CartAddHandler (in Execution Layer)
 * 
 * This remains only for backward compatibility during migration.
 * It is NOT registered as a @Component and will not be discovered by Spring.
 * 
 * Fake Commerce handler for {@link PluginAction#CART_ADD}.
 *
 * <p>Simulates adding a product to the cart.
 * Returns a deterministic confirmation based on the payload fields.</p>
 */
@Component
@AgentIdentifier("commerce.cart-add-plugin")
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
