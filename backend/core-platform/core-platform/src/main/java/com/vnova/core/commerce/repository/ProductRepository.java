package com.vnova.core.commerce.repository;

import reactor.core.publisher.Flux;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vnova.core.commerce.model.Product;
import com.vnova.core.commerce.model.StockState;

import java.util.List;
import java.util.UUID;

/**
 * Repository for Product entity providing CRUD operations and custom queries
 * for filtering by stock state and categories.
 */
@Repository
public interface ProductRepository extends R2dbcRepository<Product, String> {
    
    /**
     * Find all products with a specific stock state.
     *
     * @param stockState the stock state to filter by
     * @return flux of products matching the stock state
     */
    Flux<Product> findByStockState(StockState stockState);
    
    /**
     * Find all products belonging to a specific category.
     * Uses native SQL query to access the many-to-many relationship.
     *
     * @param categoryId the UUID of the category
     * @return flux of products in the category
     */
    @Query("SELECT p.* FROM products p JOIN product_categories pc ON p.id = pc.product_id WHERE pc.category_id = :categoryId")
    Flux<Product> findByCategoryId(@Param("categoryId") UUID categoryId);
    
    /**
     * Find products by both stock state and category.
     * Combines stock state filtering and category membership.
     *
     * @param stockState the stock state to filter by
     * @param categoryId the UUID of the category
     * @return flux of products matching both filters
     */
    @Query("SELECT p.* FROM products p JOIN product_categories pc ON p.id = pc.product_id " +
           "WHERE p.stock_state = :stockState AND pc.category_id = :categoryId")
    Flux<Product> findByStockStateAndCategoryId(
        @Param("stockState") String stockState,
        @Param("categoryId") UUID categoryId
    );
    
    /**
     * Find products with multiple stock states.
     * Useful for querying products that are either in stock or low stock.
     *
     * @param stockStates list of stock states
     * @return flux of products matching any of the stock states
     */
    Flux<Product> findByStockStateIn(List<StockState> stockStates);
}
