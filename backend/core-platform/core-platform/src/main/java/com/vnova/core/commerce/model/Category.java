package com.vnova.core.commerce.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.util.Objects;
import java.util.UUID;

/**
 * Category entity representing a product category in the commerce module.
 */
@Table("categories")
public class Category {
    @Id
    @Column("category_id")
    private UUID categoryId;

    @Column("name")
    private String name;

    @Column("parent_category_id")
    private UUID parentCategoryId;
    
    public Category() {}
    
    public Category(String name) {
        this.categoryId = UUID.randomUUID();
        this.name = name;
    }
    
    public Category(String name, UUID parentCategoryId) {
        this.categoryId = UUID.randomUUID();
        this.name = name;
        this.parentCategoryId = parentCategoryId;
    }
    
    public Category(UUID categoryId, String name, UUID parentCategoryId) {
        this.categoryId = categoryId;
        this.name = name;
        this.parentCategoryId = parentCategoryId;
    }
    
    public UUID getCategoryId() {
        return categoryId;
    }
    
    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public UUID getParentCategoryId() {
        return parentCategoryId;
    }
    
    public void setParentCategoryId(UUID parentCategoryId) {
        this.parentCategoryId = parentCategoryId;
    }
    


    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Category category = (Category) o;
        return Objects.equals(categoryId, category.categoryId);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(categoryId);
    }
    
    @Override
    public String toString() {
        return "Category{" +
                "categoryId=" + categoryId +
                ", name='" + name + '\'' +
                ", parentCategoryId=" + parentCategoryId +
                '}';
    }
}
