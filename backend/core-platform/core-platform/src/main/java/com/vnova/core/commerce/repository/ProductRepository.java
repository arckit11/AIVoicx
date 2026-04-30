package com.vnova.core.commerce.repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vnova.core.commerce.model.Product;

import java.util.UUID;

/**
 * Repository for Product entity providing CRUD operations using Spring Data R2DBC.
 * 
 * Database schema:
 * - Table: commerce_schema.product
 * - ID: product_id (UUID)
 * - Stock: Fetched from commerce_schema.inventory table via JOIN
 * 
 * Note: Stock state is calculated in the service layer based on inventory quantity
 */
@Repository
public interface ProductRepository extends R2dbcRepository<Product, UUID> {
    
    /**
     * Find all products in a specific category (case-insensitive).
     *
     * @param category the category name to filter by
     * @return flux of products in the category
     */
        @Query("""
                SELECT * FROM commerce_schema.product
                WHERE tenant_id = :tenantId
                    AND LOWER(category) = LOWER(:category)
                ORDER BY name
                """)
        Flux<Product> findByTenantIdAndCategory(@Param("tenantId") UUID tenantId, @Param("category") String category);
    
    /**
     * Search products by name or description using ILIKE (PostgreSQL).
     * Both name and description are searched with the query pattern.
     *
     * @param query the search query
     * @return flux of matching products
     */
    @Query("""
        SELECT * FROM commerce_schema.product
          WHERE tenant_id = :tenantId
             AND (
                     name ILIKE '%' || :query || '%'
                 OR description ILIKE '%' || :query || '%'
             )
        ORDER BY name
        """)
     Flux<Product> searchByTenantIdAndNameOrDescription(@Param("tenantId") UUID tenantId, @Param("query") String query);
    
    /**
     * Find all products ordered by name.
     *
     * @return flux of all products
     */
        @Query("SELECT * FROM commerce_schema.product WHERE tenant_id = :tenantId ORDER BY name")
        Flux<Product> findAllOrdered(@Param("tenantId") UUID tenantId);

        @Query("""
                SELECT * FROM commerce_schema.product
                WHERE tenant_id = :tenantId
                    AND product_id = :productId
                """)
        Mono<Product> findByTenantIdAndProductId(@Param("tenantId") UUID tenantId, @Param("productId") UUID productId);
}
