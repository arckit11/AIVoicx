package com.vnova.core.commerce.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vnova.core.commerce.model.Category;

/**
 * Repository for Category entity providing CRUD operations and queries
 * for hierarchy traversal and category filtering.
 */
@Repository
public interface CategoryRepository extends JpaRepository<Category, UUID> {
    
    /**
     * Find a category by its name.
     *
     * @param name the category name
     * @return an Optional containing the category if found
     */
    Optional<Category> findByName(String name);
    
    /**
     * Find all root categories (categories with no parent).
     *
     * @return list of root categories
     */
    List<Category> findByParentCategoryIdIsNull();
    
    /**
     * Find all subcategories of a specific parent category.
     * Useful for building category hierarchies.
     *
     * @param parentCategoryId the UUID of the parent category
     * @return list of categories that have this parent
     */
    List<Category> findByParentCategoryId(UUID parentCategoryId);
    
    /**
     * Find categories containing a specific product.
     * Navigates the many-to-many relationship from category side.
     *
     * @param productId the ID of the product
     * @return list of categories containing this product
     */
    @Query("SELECT DISTINCT c FROM Category c JOIN c.products p WHERE p.id = :productId")
    List<Category> findCategoriesByProductId(@Param("productId") String productId);
}
