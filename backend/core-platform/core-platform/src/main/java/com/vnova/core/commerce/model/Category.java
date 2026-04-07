package com.vnova.core.commerce.model;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

/**
 * Category entity representing a product category in the commerce module.
 * Supports category hierarchies through parentCategoryId references.
 * Maintains many-to-many relationships with products via lazy loading.
 */
@Entity
@Table(name = "categories")
public class Category {
    @Id
    private UUID categoryId;
    private String name;
    private UUID parentCategoryId;
    
    @ManyToMany(fetch = FetchType.LAZY, mappedBy = "categories")
    private Set<Product> products = new HashSet<>();
    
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
    
    public Set<Product> getProducts() {
        return products;
    }
    
    public void setProducts(Set<Product> products) {
        this.products = products;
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
                ", products=" + (products != null ? products.size() + " products" : "null") +
                '}';
    }
}
