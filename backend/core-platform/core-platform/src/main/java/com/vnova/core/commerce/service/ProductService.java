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
        return tenantIdMono()
            .flatMapMany(tenantId -> productRepository.findAllOrdered(tenantId)
                .flatMap(product -> enrichWithStock(tenantId, product)));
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
        
        return tenantIdMono()
            .flatMapMany(tenantId -> productRepository
                .searchByTenantIdAndNameOrDescription(tenantId, query.trim())
                .flatMap(product -> enrichWithStock(tenantId, product)));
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
        
        return tenantIdMono()
            .flatMapMany(tenantId -> productRepository.findByTenantIdAndCategory(tenantId, category)
                .flatMap(product -> enrichWithStock(tenantId, product)));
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

    private Mono<UUID> tenantIdMono() {
        return ReactiveTenantContext.getTenantId()
                .map(UUID::fromString)
                .onErrorReturn(DEFAULT_TENANT_ID)
                .switchIfEmpty(Mono.just(DEFAULT_TENANT_ID));
    }
}
