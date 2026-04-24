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
 * Use: com.vnova.execution.commerce.handlers.CatalogSearchHandler (in Execution Layer)
 * 
 * This remains only for backward compatibility during migration.
 * It is NOT registered as a @Component and will not be discovered by Spring.
 * 
 * Fake Commerce handler for {@link PluginAction#CATALOG_SEARCH}.
 *
 * <p>Deterministically returns a simulated product catalog
 * based on the {@code query} field in the payload.</p>
 */
@Component
@AgentIdentifier("commerce.catalog-search-plugin")
@AgentMetadata(
        name = "Catalog Search Plugin Agent",
        version = "1.0.0",
        description = "Searches the product catalog and returns structured product matches for a shopper query.",
        goal = "Help shoppers discover relevant products from the catalog."
)
public class CatalogSearchPluginHandler implements PluginActionHandler {

    private final PluginResponseBuilder responseBuilder;

    public CatalogSearchPluginHandler(PluginResponseBuilder responseBuilder) {
        this.responseBuilder = responseBuilder;
    }

    @Override
    public PluginAction supportedAction() {
        return PluginAction.CATALOG_SEARCH;
    }

    @Override
    public PluginResponse execute(PluginCommand command) {
        Map<String, Object> payload = command.payload();
        String query = payload != null ? (String) payload.getOrDefault("query", "") : "";

        // Deterministic fake product list based on the query hash
        long hash = deterministicHash(query);
        int productCount = (int) (Math.abs(hash) % 5) + 1; // 1-5 products

        List<Map<String, Object>> products = new java.util.ArrayList<>();
        for (int i = 1; i <= productCount; i++) {
            Map<String, Object> product = new LinkedHashMap<>();
            product.put("sku_id", "SKU-" + Math.abs(hash + i));
            product.put("name", "Product " + i + " for \"" + query + "\"");
            product.put("price", 10.0 + (Math.abs(hash + i) % 990));
            product.put("in_stock", (hash + i) % 3 != 0);
            products.add(product);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("query", query);
        result.put("total_results", productCount);
        result.put("products", products);
        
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
