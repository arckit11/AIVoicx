package com.vnova.execution.plugin.data;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vnova.execution.plugin.model.StockState;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface DatabaseProductRepository extends Repository<DatabaseProductEntity, String> {

    @Query("""
            SELECT
                p.product_id::text AS id,
                p.name AS name,
                p.category AS category,
                p.price AS price,
                p.description AS description,
                COALESCE(i.stock, 0) AS stock_quantity,
                CASE
                    WHEN COALESCE(i.stock, 0) = 0 THEN 'OUT_OF_STOCK'
                    WHEN COALESCE(i.stock, 0) < 5 THEN 'LOW_STOCK'
                    ELSE 'IN_STOCK'
                END AS stock_state
            FROM commerce_schema.product p
            LEFT JOIN commerce_schema.inventory i ON i.product_id = p.product_id
            ORDER BY p.name ASC
            """)
    Flux<DatabaseProductEntity> findAllProducts();

    @Query("""
            SELECT
                p.product_id::text AS id,
                p.name AS name,
                p.category AS category,
                p.price AS price,
                p.description AS description,
                COALESCE(i.stock, 0) AS stock_quantity,
                CASE
                    WHEN COALESCE(i.stock, 0) = 0 THEN 'OUT_OF_STOCK'
                    WHEN COALESCE(i.stock, 0) < 5 THEN 'LOW_STOCK'
                    ELSE 'IN_STOCK'
                END AS stock_state
            FROM commerce_schema.product p
            LEFT JOIN commerce_schema.inventory i ON i.product_id = p.product_id
            WHERE p.product_id::text = :productId
            """)
    Mono<DatabaseProductEntity> findProductById(@Param("productId") String productId);

    @Query("""
            SELECT
                p.product_id::text AS id,
                p.name AS name,
                p.category AS category,
                p.price AS price,
                p.description AS description,
                COALESCE(i.stock, 0) AS stock_quantity,
                CASE
                    WHEN COALESCE(i.stock, 0) = 0 THEN 'OUT_OF_STOCK'
                    WHEN COALESCE(i.stock, 0) < 5 THEN 'LOW_STOCK'
                    ELSE 'IN_STOCK'
                END AS stock_state
            FROM commerce_schema.product p
            LEFT JOIN commerce_schema.inventory i ON i.product_id = p.product_id
            WHERE LOWER(COALESCE(p.category, '')) = LOWER(:category)
            ORDER BY p.name ASC
            """)
    Flux<DatabaseProductEntity> findProductsByCategory(@Param("category") String category);

    @Query("""
            SELECT
                p.product_id::text AS id,
                p.name AS name,
                p.category AS category,
                p.price AS price,
                p.description AS description,
                COALESCE(i.stock, 0) AS stock_quantity,
                CASE
                    WHEN COALESCE(i.stock, 0) = 0 THEN 'OUT_OF_STOCK'
                    WHEN COALESCE(i.stock, 0) < 5 THEN 'LOW_STOCK'
                    ELSE 'IN_STOCK'
                END AS stock_state
            FROM commerce_schema.product p
            LEFT JOIN commerce_schema.inventory i ON i.product_id = p.product_id
            WHERE CASE
                    WHEN COALESCE(i.stock, 0) = 0 THEN 'OUT_OF_STOCK'
                    WHEN COALESCE(i.stock, 0) < 5 THEN 'LOW_STOCK'
                    ELSE 'IN_STOCK'
                  END = :stockState
            ORDER BY p.name ASC
            """)
    Flux<DatabaseProductEntity> findProductsByStockState(@Param("stockState") StockState stockState);

    @Query("""
            SELECT
                p.product_id::text AS id,
                p.name AS name,
                p.category AS category,
                p.price AS price,
                p.description AS description,
                COALESCE(i.stock, 0) AS stock_quantity,
                CASE
                    WHEN COALESCE(i.stock, 0) = 0 THEN 'OUT_OF_STOCK'
                    WHEN COALESCE(i.stock, 0) < 5 THEN 'LOW_STOCK'
                    ELSE 'IN_STOCK'
                END AS stock_state
            FROM commerce_schema.product p
            LEFT JOIN commerce_schema.inventory i ON i.product_id = p.product_id
            WHERE LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(p.description, '')) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(p.category, '')) LIKE LOWER(CONCAT('%', :query, '%'))
            ORDER BY
                CASE
                    WHEN LOWER(p.name) = LOWER(:query) THEN 0
                    WHEN LOWER(p.name) LIKE LOWER(CONCAT(:query, '%')) THEN 1
                    WHEN LOWER(COALESCE(p.category, '')) = LOWER(:query) THEN 2
                    ELSE 3
                END,
                p.name ASC
            """)
    Flux<DatabaseProductEntity> searchProducts(@Param("query") String query);
}
