package com.vnova.core.commerce.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vnova.core.commerce.model.Product;
import com.vnova.core.commerce.model.StockState;

/**
 * Repository for Product entity providing CRUD operations and custom queries
 * for filtering by stock state and categories.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, String> {
    
    /**
     * Find all products with a specific stock state.
     *
     * @param stockState the stock state to filter by
     * @return list of products matching the stock state
     */
    List<Product> findByStockState(StockState stockState);
    
    /**
     * Find all products belonging to a specific category.
     * Uses JPQL query to access the many-to-many relationship.
     *
     * @param categoryId the UUID of the category
     * @return list of products in the category
     */
    @Query("SELECT DISTINCT p FROM Product p JOIN p.categories c WHERE c.categoryId = :categoryId")
    List<Product> findByCategoryId(@Param("categoryId") UUID categoryId);
    
    /**
     * Find products by both stock state and category.
     * Combines stock state filtering and category membership.
     *
     * @param stockState the stock state to filter by
     * @param categoryId the UUID of the category
     * @return list of products matching both filters
     */
    @Query("SELECT DISTINCT p FROM Product p JOIN p.categories c " +
           "WHERE p.stockState = :stockState AND c.categoryId = :categoryId")
    List<Product> findByStockStateAndCategoryId(
        @Param("stockState") StockState stockState,
        @Param("categoryId") UUID categoryId
    );
    
    /**
     * Find products with multiple stock states.
     * Useful for querying products that are either in stock or low stock.
     *
     * @param stockStates list of stock states
     * @return list of products matching any of the stock states
     */
    List<Product> findByStockStateIn(List<StockState> stockStates);
}
