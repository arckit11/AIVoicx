package com.vnova.execution.plugin.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Product model representing an item in the product catalog.
 * Supports multiple categories and deterministic stock tracking.
 * 
 * ✓ CATEGORY HANDLING: Both category (primary) and categories (multi) supported
 * ✓ STOCK STATE: Automatically calculated from quantity via determineStockState()
 * ✓ DETERMINISM: All stock state calculations are deterministic
 */
public class Product {
    private String id;
    private String name;
    private String category;
    private List<String> categories;
    private BigDecimal price;
    private String description;
    private String imageUrl;
    private String currency;
    private int stockQuantity;
    private StockState stockState;
    
    public Product() {}
    
    public Product(String id, String name, String category, BigDecimal price, String description) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.categories = new ArrayList<>();  // Initialize empty list for consistency
        this.price = price;
        this.description = description;
        this.imageUrl = "";
        this.currency = "INR";
        this.stockQuantity = 0;
        this.stockState = StockState.OUT_OF_STOCK;
    }
    
    public Product(String id, String name, String category, BigDecimal price, String description, 
                   List<String> categories, int stockQuantity) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.categories = categories != null ? categories : new ArrayList<>();  // Defensive: ensure non-null
        this.price = price;
        this.description = description;
        this.imageUrl = "";
        this.currency = "INR";
        this.stockQuantity = stockQuantity;
        this.stockState = determineStockState(stockQuantity);
    }
    
    /**
     * Extended constructor with imageUrl and currency support
     * ✓ DETERMINISM: All fields deterministic
     */
    public Product(String id, String name, String category, BigDecimal price, String description,
                   List<String> categories, int stockQuantity, String imageUrl, String currency) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.categories = categories != null ? categories : new ArrayList<>();  // Defensive: ensure non-null
        this.price = price;
        this.description = description;
        this.imageUrl = imageUrl != null ? imageUrl : "";
        this.currency = currency != null ? currency : "INR";
        this.stockQuantity = stockQuantity;
        this.stockState = determineStockState(stockQuantity);
    }
    
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getCategory() {
        return category;
    }
    
    public void setCategory(String category) {
        this.category = category;
    }
    
    public BigDecimal getPrice() {
        return price;
    }
    
    public void setPrice(BigDecimal price) {
        this.price = price;
    }
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
    
    public String getImageUrl() {
        return imageUrl;
    }
    
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
    
    public String getCurrency() {
        return currency;
    }
    
    public void setCurrency(String currency) {
        this.currency = currency != null ? currency : "INR";
    }
    
    public List<String> getCategories() {
        return categories;
    }
    
    public void setCategories(List<String> categories) {
        this.categories = categories;
    }
    
    public int getStockQuantity() {
        return stockQuantity;
    }
    
    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
        this.stockState = determineStockState(stockQuantity);
    }
    
    public StockState getStockState() {
        return stockState;
    }
    
    public void setStockState(StockState stockState) {
        this.stockState = stockState;
    }
    
    /**
     * Determines stock state based on quantity.
     * ✓ DETERMINISM: Pure function, no randomness
     */
    private static StockState determineStockState(int quantity) {
        if (quantity == 0) {
            return StockState.OUT_OF_STOCK;
        } else if (quantity < 5) {
            return StockState.LOW_STOCK;
        } else {
            return StockState.IN_STOCK;
        }
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Product product = (Product) o;
        return Objects.equals(id, product.id);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
    
    @Override
    public String toString() {
        return "Product{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", category='" + category + '\'' +
                ", categories=" + categories +
                ", price=" + price +
                ", currency='" + currency + '\'' +
                ", description='" + description + '\'' +
                ", imageUrl='" + imageUrl + '\'' +
                ", stockQuantity=" + stockQuantity +
                ", stockState=" + stockState +
                '}';
    }
}
