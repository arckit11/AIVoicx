package com.vnova.core.commerce.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.vnova.core.authorization.ReactiveTenantContext;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;

import com.vnova.execution.plugin.model.Product;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class DatabaseProductCatalogService {

    private static final String DEFAULT_CURRENCY = "INR";
    private static final String DEFAULT_IMAGE_URL = "";
    private static final UUID DEFAULT_TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final DatabaseClient databaseClient;

    public DatabaseProductCatalogService(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    public Flux<Product> getAllProducts() {
        return tenantIdMono().flatMapMany(tenantId -> databaseClient
                .sql("""
                        SELECT
                          p.product_id,
                          p.name,
                          p.description,
                          p.price,
                          p.category,
                          COALESCE(i.stock, 0) AS stock
                        FROM commerce_schema.product p
                                                                                                LEFT JOIN commerce_schema.inventory i
                                                                                                        ON i.product_id = p.product_id
                                                                                                 AND i.tenant_id = :tenantId
                                                                                                WHERE p.tenant_id = :tenantId
                        ORDER BY p.name
                        """)
                .bind("tenantId", tenantId)
                .map((row, metadata) -> mapRowToProduct(
                        row.get("product_id", UUID.class),
                        row.get("name", String.class),
                        row.get("description", String.class),
                        row.get("category", String.class),
                        row.get("price", BigDecimal.class),
                        row.get("stock", Integer.class)))
                .all());
    }

    public Mono<Product> getProductById(String productId) {
        return tenantIdMono().flatMap(tenantId -> databaseClient
                .sql("""
                        SELECT
                          p.product_id,
                          p.name,
                          p.description,
                          p.price,
                          p.category,
                          COALESCE(i.stock, 0) AS stock
                        FROM commerce_schema.product p
                                                                                                LEFT JOIN commerce_schema.inventory i
                                                                                                        ON i.product_id = p.product_id
                                                                                                 AND i.tenant_id = :tenantId
                        WHERE p.tenant_id = :tenantId
                          AND p.product_id = CAST(:productId AS uuid)
                        """)
                .bind("tenantId", tenantId)
                .bind("productId", productId)
                .map((row, metadata) -> mapRowToProduct(
                        row.get("product_id", UUID.class),
                        row.get("name", String.class),
                        row.get("description", String.class),
                        row.get("category", String.class),
                        row.get("price", BigDecimal.class),
                        row.get("stock", Integer.class)))
                .one());
    }

    public Flux<Product> getProductsByCategory(String category) {
        return tenantIdMono().flatMapMany(tenantId -> databaseClient
                .sql("""
                        SELECT
                          p.product_id,
                          p.name,
                          p.description,
                          p.price,
                          p.category,
                          COALESCE(i.stock, 0) AS stock
                        FROM commerce_schema.product p
                                                                                                LEFT JOIN commerce_schema.inventory i
                                                                                                        ON i.product_id = p.product_id
                                                                                                 AND i.tenant_id = :tenantId
                        WHERE p.tenant_id = :tenantId
                          AND LOWER(p.category) = LOWER(:category)
                        ORDER BY p.name
                        """)
                .bind("tenantId", tenantId)
                .bind("category", category)
                .map((row, metadata) -> mapRowToProduct(
                        row.get("product_id", UUID.class),
                        row.get("name", String.class),
                        row.get("description", String.class),
                        row.get("category", String.class),
                        row.get("price", BigDecimal.class),
                        row.get("stock", Integer.class)))
                .all());
    }

    public Flux<Product> searchProducts(String query) {
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) {
            return Flux.empty();
        }

        return tenantIdMono().flatMapMany(tenantId -> databaseClient
                .sql("""
                        SELECT
                          p.product_id,
                          p.name,
                          p.description,
                          p.price,
                          p.category,
                          COALESCE(i.stock, 0) AS stock
                                                                FROM commerce_schema.product p
                                                                                                LEFT JOIN commerce_schema.inventory i
                                                                                                        ON i.product_id = p.product_id
                                                                                                 AND i.tenant_id = :tenantId
                                                                WHERE p.tenant_id = :tenantId
                                                                  AND (
                                                                                  p.name ILIKE '%' || :q || '%'
                                                                          OR p.description ILIKE '%' || :q || '%'
                                                                  )
                        ORDER BY p.name
                        """)
                                         .bind("tenantId", tenantId)
                .bind("q", q)
                .map((row, metadata) -> mapRowToProduct(
                        row.get("product_id", UUID.class),
                        row.get("name", String.class),
                        row.get("description", String.class),
                        row.get("category", String.class),
                        row.get("price", BigDecimal.class),
                        row.get("stock", Integer.class)))
                                .all());
    }

        private Mono<UUID> tenantIdMono() {
                return ReactiveTenantContext.getTenantId()
                                .map(UUID::fromString)
                                .onErrorReturn(DEFAULT_TENANT_ID)
                                .switchIfEmpty(Mono.just(DEFAULT_TENANT_ID));
        }

    private static Product mapRowToProduct(
            UUID productId,
            String name,
            String description,
            String category,
            BigDecimal price,
            Integer stockQuantity) {
        String id = productId == null ? null : productId.toString();
        String normalizedName = name == null ? "" : name;
        String normalizedCategory = category == null ? "" : category;
        BigDecimal normalizedPrice = price == null ? BigDecimal.ZERO : price;
        String normalizedDescription = description == null ? "" : description;
        int normalizedStock = stockQuantity == null ? 0 : stockQuantity;

        List<String> categories = normalizedCategory.isEmpty() ? List.of() : List.of(normalizedCategory);
        return new Product(
                id,
                normalizedName,
                normalizedCategory,
                normalizedPrice,
                normalizedDescription,
                categories,
                normalizedStock,
                DEFAULT_IMAGE_URL,
                DEFAULT_CURRENCY);
    }
}

