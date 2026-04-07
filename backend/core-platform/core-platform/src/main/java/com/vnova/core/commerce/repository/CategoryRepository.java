package com.vnova.core.commerce.repository;

import java.util.UUID;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vnova.core.commerce.model.Category;

/**
 * Repository for Category entity providing CRUD operations and queries
 * for hierarchy traversal and category filtering.
 */
@Repository
public interface CategoryRepository extends R2dbcRepository<Category, UUID> {
    
    /**
     * Find a category by its name.
     *
     * @param name the category name
     * @return a Mono containing the category if found
     */
    Mono<Category> findByName(String name);
    
    /**
     * Find all root categories (categories with no parent).
     *
     * @return flux of root categories
     */
    Flux<Category> findByParentCategoryIdIsNull();
    
    /**
     * Find all subcategories of a specific parent category.
     * Useful for building category hierarchies.
     *
     * @param parentCategoryId the UUID of the parent category
     * @return flux of categories that have this parent
     */
    Flux<Category> findByParentCategoryId(UUID parentCategoryId);
    
    /**
     * Find categories containing a specific product.
     * Navigates the many-to-many relationship from category side.
     * 
     * Note: This requires a join with product_categories table.
     *
     * @param productId the ID of the product
     * @return flux of categories containing this product
     */
    @Query("SELECT c.* FROM categories c JOIN product_categories pc ON c.category_id = pc.category_id WHERE pc.product_id = :productId")
    Flux<Category> findCategoriesByProductId(@Param("productId") String productId);
}
