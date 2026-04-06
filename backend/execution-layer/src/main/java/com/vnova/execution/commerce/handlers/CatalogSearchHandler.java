package com.vnova.execution.commerce.handlers;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.plugin.PluginActionHandler;
import com.vnova.core.plugin.PluginResponseBuilder;
import com.vnova.execution.plugin.ProductExecutionGateway;
import com.vnova.execution.plugin.model.Product;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Execution Layer handler for CATALOG_SEARCH.
 * 
 * Uses ProductExecutionGateway which routes to appropriate product plugin.
 */
@Component
public class CatalogSearchHandler implements PluginActionHandler {

    private final ProductExecutionGateway productGateway;
    private final PluginResponseBuilder responseBuilder;

    public CatalogSearchHandler(ProductExecutionGateway productGateway, PluginResponseBuilder responseBuilder) {
        this.productGateway = productGateway;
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

        List<Product> searchResults = productGateway.searchProducts(query);

        List<Map<String, Object>> products = searchResults.stream()
                .map(p -> {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("sku_id", p.getId());
                    entry.put("name", p.getName());
                    entry.put("price", p.getPrice());
                    entry.put("description", p.getDescription());
                    entry.put("category", p.getCategory());
                    return entry;
                })
                .collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("query", query);
        result.put("total_results", products.size());
        result.put("products", products);

        return responseBuilder.buildSuccess(command, result);
    }
}
