package com.vnova.core.commerce.service;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;

import com.vnova.core.commerce.dto.ProductResponse;
import com.vnova.core.commerce.model.Product;
import com.vnova.core.commerce.repository.ProductRepository;
import com.vnova.core.authorization.ReactiveTenantContext;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * ProductService - Core service for product catalog operations.
 * 
 * Architecture:
 * - Data Source: Database (commerce_schema.product)
 * - NOT calling execution layer for product fetching
 * - Stock information: Queried from commerce_schema.inventory table
 * 
 * Provides methods for:
 * 1. getAllProducts() - Returns all products with stock info
 * 2. getProductById(UUID id) - Returns single product with stock info
 * 3. searchProducts(String query) - Full-text search by name/description
 * 4. getProductsByCategory(String category) - Filter by category
 */
@Service
public class ProductService {

    private static final UUID DEFAULT_TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final ProductRepository productRepository;
    private final DatabaseClient databaseClient;

    public ProductService(ProductRepository productRepository, DatabaseClient databaseClient) {
        this.productRepository = productRepository;
        this.databaseClient = databaseClient;
    }

    /**
     * Retrieve all products with stock information.
     * Stock data is fetched from commerce_schema.inventory table.
     * 
     * @return Flux of ProductResponse objects containing product and stock info
     */
    public Flux<ProductResponse> getAllProducts() {
        return findProducts(null, null, null, null, null);
    }

    /**
     * Retrieve a specific product by ID with stock information.
     * 
     * @param productId UUID of the product
     * @return Mono of ProductResponse or empty if not found
     */
    public Mono<ProductResponse> getProductById(UUID productId) {
        return tenantIdMono()
            .flatMap(tenantId -> productRepository.findByTenantIdAndProductId(tenantId, productId)
                .flatMap(product -> enrichWithStock(tenantId, product)));
    }

    /**
     * Search products by name or description.
     * 
     * @param query the search query string
     * @return Flux of matching ProductResponse objects
     */
    public Flux<ProductResponse> searchProducts(String query) {
        if (query == null || query.trim().isEmpty()) {
            return Flux.empty();
        }

        return findProducts(query, null, null, null, null);
    }

    public Flux<ProductResponse> searchProducts(
            String query,
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String stockState) {
        return findProducts(query, category, minPrice, maxPrice, stockState);
    }

    private Flux<ProductResponse> findProducts(
            String query,
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String stockState) {
        String normalizedQuery = normalize(query);
        String normalizedCategory = normalizeCategory(category);
        String normalizedStockState = normalizeStockState(stockState);

        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            return Flux.empty();
        }

        return tenantIdMono()
            .flatMapMany(tenantId -> queryProducts(
                tenantId,
                normalizedQuery,
                normalizedCategory,
                minPrice,
                maxPrice,
                normalizedStockState
            ));
    }

    /**
     * Retrieve products by category (case-insensitive).
     * 
     * @param category the category name
     * @return Flux of ProductResponse objects in the category
     */
    public Flux<ProductResponse> getProductsByCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            return Flux.empty();
        }

        return findProducts(null, category, null, null, null);
    }

    public Flux<ProductResponse> getProductsByCategory(
            String category,
            String query,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String stockState) {
        if (category == null || category.trim().isEmpty()) {
            return Flux.empty();
        }

        return findProducts(query, category, minPrice, maxPrice, stockState);
    }

    /**
     * Enrich a Product entity with stock information from the inventory table.
     * Stock state is calculated based on quantity:
     * - 0 units: OUT_OF_STOCK
     * - 1-10 units: LOW_STOCK
     * - > 10 units: IN_STOCK
     * 
     * @param product the Product entity to enrich
     * @return Mono of ProductResponse with stock information
     */
    private Mono<ProductResponse> enrichWithStock(UUID tenantId, Product product) {
        return getStockQuantity(tenantId, product.getId())
                .map(stockQuantity -> new ProductResponse(
                        product.getId(),
                        product.getName(),
                        product.getDescription(),
                        product.getPrice(),
                        product.getCategory(),
                        stockQuantity
                ))
                .defaultIfEmpty(new ProductResponse(
                        product.getId(),
                        product.getName(),
                        product.getDescription(),
                        product.getPrice(),
                        product.getCategory(),
                        0  // Default stock quantity if inventory not found
                ));
    }

    /**
     * Get stock quantity for a product from the inventory table.
     * 
     * @param tenantId the tenant UUID
     * @param productId the product UUID
     * @return Mono of stock quantity or empty if not found
     */
    private Mono<Integer> getStockQuantity(UUID tenantId, UUID productId) {
        return databaseClient
                .sql("SELECT stock FROM commerce_schema.inventory WHERE tenant_id = :tenantId AND product_id = :productId")
                .bind("tenantId", tenantId)
                .bind("productId", productId)
                .map((row, metadata) -> row.get("stock", Integer.class))
                .first();
    }

    private Flux<ProductResponse> queryProducts(
            UUID tenantId,
            String query,
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String stockState) {
        StringBuilder sql = new StringBuilder("""
                SELECT p.product_id,
                       p.name,
                       p.description,
                       p.price,
                       p.category,
                       COALESCE(i.stock, 0) AS stock_quantity
                FROM commerce_schema.product p
                LEFT JOIN commerce_schema.inventory i
                  ON i.tenant_id = p.tenant_id
                 AND i.product_id = p.product_id
                WHERE p.tenant_id = :tenantId
                """);

        if (query != null) {
            sql.append("""
                    AND (
                           p.name ILIKE :queryPattern
                        OR p.description ILIKE :queryPattern
                    )
                    """);
        }
        if (category != null) {
            sql.append("AND LOWER(p.category) = LOWER(:category)\n");
        }
        if (minPrice != null) {
            sql.append("AND p.price >= :minPrice\n");
        }
        if (maxPrice != null) {
            sql.append("AND p.price <= :maxPrice\n");
        }
        if ("OUT_OF_STOCK".equals(stockState)) {
            sql.append("AND COALESCE(i.stock, 0) = 0\n");
        } else if ("LOW_STOCK".equals(stockState)) {
            sql.append("AND COALESCE(i.stock, 0) > 0 AND COALESCE(i.stock, 0) <= 10\n");
        } else if ("IN_STOCK".equals(stockState)) {
            sql.append("AND COALESCE(i.stock, 0) > 10\n");
        }

        sql.append("ORDER BY p.name");

        var spec = databaseClient.sql(sql.toString())
                .bind("tenantId", tenantId);

        if (query != null) {
            spec = spec.bind("queryPattern", "%" + query + "%");
        }
        if (category != null) {
            spec = spec.bind("category", category);
        }
        if (minPrice != null) {
            spec = spec.bind("minPrice", minPrice);
        }
        if (maxPrice != null) {
            spec = spec.bind("maxPrice", maxPrice);
        }

        return spec.map((row, metadata) -> new ProductResponse(
                row.get("product_id", UUID.class),
                row.get("name", String.class),
                row.get("description", String.class),
                row.get("price", BigDecimal.class),
                row.get("category", String.class),
                row.get("stock_quantity", Integer.class)
        )).all();
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeCategory(String category) {
        String normalized = normalize(category);
        if (normalized == null || "all".equalsIgnoreCase(normalized)) {
            return null;
        }
        return normalized;
    }

    private String normalizeStockState(String stockState) {
        String normalized = normalize(stockState);
        return normalized == null ? null : normalized.toUpperCase();
    }

    private Mono<UUID> tenantIdMono() {
        return ReactiveTenantContext.getTenantId()
                .map(UUID::fromString)
                .onErrorReturn(DEFAULT_TENANT_ID)
                .switchIfEmpty(Mono.just(DEFAULT_TENANT_ID));
    }
}
