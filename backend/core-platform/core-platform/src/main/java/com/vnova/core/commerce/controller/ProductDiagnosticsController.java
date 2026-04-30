package com.vnova.core.commerce.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.core.authorization.ReactiveTenantContext;

import reactor.core.publisher.Mono;

/**
 * Diagnostic controller to help troubleshoot product catalog issues.
 * Checks database connectivity, table existence, and data availability.
 * 
 * Endpoints:
 * - GET /api/v1/products/diagnostics/health
 * - GET /api/v1/products/diagnostics/tables
 * - GET /api/v1/products/diagnostics/data-count
 */
@RestController
@RequestMapping("/api/v1/products/diagnostics")
public class ProductDiagnosticsController {

    private static final Logger log = LoggerFactory.getLogger(ProductDiagnosticsController.class);
    private final DatabaseClient databaseClient;

    public ProductDiagnosticsController(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    /**
     * Check database connectivity and basic health
     */
    @GetMapping("/health")
    public Mono<ResponseEntity<Map<String, Object>>> checkHealth() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "OK");
        response.put("service", "product-catalog");
        response.put("timestamp", System.currentTimeMillis());
        
        return Mono.just(ResponseEntity.ok(response));
    }

    /**
     * Check if commerce schema and product table exist
     */
    @GetMapping("/tables")
    public Mono<ResponseEntity<Map<String, Object>>> checkTables() {
        return databaseClient
                .sql("""
                    SELECT EXISTS (
                        SELECT FROM information_schema.tables 
                        WHERE table_schema = 'commerce_schema' 
                        AND table_name = 'product'
                    ) as product_exists
                    """)
                .map((row, metadata) -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("product_table_exists", row.get("product_exists", Boolean.class));
                    result.put("schema", "commerce_schema");
                    return result;
                })
                .first()
                .flatMap(result -> checkInventoryTable(result))
                .map(ResponseEntity::ok)
                .onErrorResume(e -> {
                    log.error("Error checking tables: ", e);
                    Map<String, Object> error = new HashMap<>();
                    error.put("error", "Failed to check tables: " + e.getMessage());
                    error.put("status", "FAILED");
                    return Mono.just(ResponseEntity.status(500).body(error));
                });
    }

    private Mono<Map<String, Object>> checkInventoryTable(Map<String, Object> result) {
        return databaseClient
                .sql("""
                    SELECT EXISTS (
                        SELECT FROM information_schema.tables 
                        WHERE table_schema = 'commerce_schema' 
                        AND table_name = 'inventory'
                    ) as inventory_exists
                    """)
                .map((row, metadata) -> {
                    result.put("inventory_table_exists", row.get("inventory_exists", Boolean.class));
                    return result;
                })
                .first();
    }

    /**
     * Check how many products and inventory records exist
     */
    @GetMapping("/data-count")
    public Mono<ResponseEntity<Map<String, Object>>> checkDataCount() {
        return tenantIdMono().flatMap(tenantId -> databaseClient
                .sql("SELECT COUNT(*) as count FROM commerce_schema.product WHERE tenant_id = :tenantId")
                .bind("tenantId", tenantId)
                .map((row, metadata) -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("product_count", row.get("count", Long.class));
                    return result;
                })
                .first()
                .flatMap(result -> checkInventoryCount(tenantId, result))
                .map(ResponseEntity::ok)
                .onErrorResume(e -> {
                    log.error("Error checking data count: ", e);
                    Map<String, Object> error = new HashMap<>();
                    error.put("error", "Failed to count data: " + e.getMessage());
                    error.put("status", "FAILED");
                    return Mono.just(ResponseEntity.status(500).body(error));
                }));
    }

    private Mono<Map<String, Object>> checkInventoryCount(UUID tenantId, Map<String, Object> result) {
        return databaseClient
                .sql("SELECT COUNT(*) as count FROM commerce_schema.inventory WHERE tenant_id = :tenantId")
                .bind("tenantId", tenantId)
                .map((row, metadata) -> {
                    result.put("inventory_count", row.get("count", Long.class));
                    return result;
                })
                .first();
    }

    /**
     * Show sample product data (first 3 products)
     */
    @GetMapping("/sample-data")
    public Mono<ResponseEntity<Map<String, Object>>> checkSampleData() {
        return tenantIdMono().flatMap(tenantId -> databaseClient
                .sql("""
                    SELECT 
                        p.product_id,
                        p.name,
                        p.price,
                        p.category,
                        i.stock
                    FROM commerce_schema.product p
                                        LEFT JOIN commerce_schema.inventory i
                                            ON p.product_id = i.product_id
                                         AND i.tenant_id = :tenantId
                    WHERE p.tenant_id = :tenantId
                    ORDER BY p.name
                    LIMIT 3
                    """)
                .bind("tenantId", tenantId)
                .map((row, metadata) -> {
                    Map<String, Object> product = new HashMap<>();
                    product.put("product_id", row.get("product_id"));
                    product.put("name", row.get("name"));
                    product.put("price", row.get("price"));
                    product.put("category", row.get("category"));
                    product.put("stock", row.get("stock"));
                    return product;
                })
                .all()
                .collectList()
                .map(products -> {
                    Map<String, Object> response = new HashMap<>();
                    response.put("sample_products_count", products.size());
                    response.put("products", products);
                    return response;
                })
                .map(ResponseEntity::ok)
                .onErrorResume(e -> {
                    log.error("Error fetching sample data: ", e);
                    Map<String, Object> error = new HashMap<>();
                    error.put("error", "Failed to fetch sample data: " + e.getMessage());
                    error.put("status", "FAILED");
                    return Mono.just(ResponseEntity.status(500).body(error));
                }));
    }

    private Mono<UUID> tenantIdMono() {
        return ReactiveTenantContext.getTenantId().map(UUID::fromString);
    }
}
