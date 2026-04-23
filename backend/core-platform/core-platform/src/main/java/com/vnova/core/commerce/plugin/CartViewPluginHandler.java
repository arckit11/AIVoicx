package com.vnova.core.commerce.plugin;

import com.vnova.core.agent.AgentIdentifier;
import com.vnova.core.agent.AgentMetadata;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.execution.plugin.PluginResponseBuilder;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ⚠️ DEPRECATED: This handler is deprecated and should not be used.
 * 
 * Use: com.vnova.execution.commerce.handlers.CartViewHandler (in Execution Layer)
 * 
 * This remains only for backward compatibility during migration.
 * It is NOT registered as a @Component and will not be discovered by Spring.
 * 
 * Fake Commerce handler for {@link PluginAction#CART_VIEW}.
 *
 * <p>Returns a deterministic fake cart based on the {@code session_id}
 * field in the payload.</p>
 */
@Component
@AgentIdentifier("commerce.cart-view-plugin")
@AgentMetadata(
        name = "Cart View Plugin Agent",
        version = "1.0.0",
        description = "Builds a structured cart view response for the active shopping session.",
        goal = "Show the shopper the current contents of their cart."
)
public class CartViewPluginHandler implements PluginActionHandler {

    private final PluginResponseBuilder responseBuilder;

    public CartViewPluginHandler(PluginResponseBuilder responseBuilder) {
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

        long hash = deterministicHash(sessionId);
        int itemCount = (int) (Math.abs(hash) % 4) + 1; // 1-4 items

        List<Map<String, Object>> items = new java.util.ArrayList<>();
        for (int i = 1; i <= itemCount; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("cart_item_id", "CI-" + Math.abs(hash + i));
            item.put("sku_id", "SKU-" + Math.abs(hash + i * 17));
            item.put("name", "Cart Item " + i);
            item.put("quantity", (int) (Math.abs(hash + i) % 3) + 1);
            item.put("unit_price", 15.0 + (Math.abs(hash + i) % 485));
            items.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("session_id", sessionId);
        result.put("total_items", itemCount);
        result.put("items", items);
        
        return responseBuilder.buildSuccess(command, result);
    }

    private static long deterministicHash(String input) {
        long hash = 5381;
        for (int i = 0; i < input.length(); i++) {
            hash = ((hash << 5) + hash) + input.charAt(i);
        }
        return hash;
    }
}
