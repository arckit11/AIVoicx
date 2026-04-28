package com.vnova.execution.commerce.controller;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.execution.plugin.PluginManager;
import com.vnova.execution.plugin.ProductCatalogPlugin;
import com.vnova.execution.plugin.model.Product;

@RestController
@RequestMapping("/api/execution/products")
public class ExecutionProductController {

    private static final Logger log = LoggerFactory.getLogger(ExecutionProductController.class);

    private final PluginManager pluginManager;

    @Autowired
    public ExecutionProductController(PluginManager pluginManager) {
        this.pluginManager = pluginManager;
    }

    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        log.debug("Fetching all products via {}", plugin.getClass().getSimpleName());
        return ResponseEntity.ok(plugin.getAllProducts());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable String id) {
        Optional<Product> product = pluginManager.getDefaultPlugin().getProductById(id);
        return product.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<List<Product>> getProductsByCategory(@PathVariable String category) {
        return ResponseEntity.ok(pluginManager.getDefaultPlugin().getProductsByCategory(category));
    }

    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchProducts(
            @RequestParam(value = "q", required = false, defaultValue = "") String keyword,
            @RequestParam(value = "limit", required = false, defaultValue = "20") int limit) {
        List<Product> results = pluginManager.getDefaultPlugin().getAllProducts().stream()
                .filter(p -> keyword.isEmpty()
                        || p.getName().toLowerCase().contains(keyword.toLowerCase())
                        || (p.getDescription() != null && p.getDescription().toLowerCase().contains(keyword.toLowerCase())))
                .limit(limit)
                .toList();

        return ResponseEntity.ok(Map.of(
                "keyword", keyword,
                "total_matches", results.size(),
                "limit", limit,
                "products", results));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "execution-layer-products",
                "plugin", plugin.getClass().getSimpleName()));
    }
}
