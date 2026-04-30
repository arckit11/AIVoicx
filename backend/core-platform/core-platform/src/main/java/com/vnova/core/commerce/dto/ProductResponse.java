package com.vnova.core.commerce.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO for Product response returned by the Core API.
 * 
 * This DTO includes:
 * - Product basic info (id, name, price, category, description)
 * - Stock information (stockQuantity, stockState)
 * - Frontend-friendly fields (imageUrl, currency)
 * 
 * Format: JSON
 * Endpoint: GET /api/v1/products
 */
public class ProductResponse {
    private String id;
    private String name;
    private String description;
    private BigDecimal price;
    private String category;
    private String currency;
    private String imageUrl;
    private Integer stockQuantity;
    private String stockState;

    // Constructors
    public ProductResponse() {}

    public ProductResponse(UUID id, String name, String description, BigDecimal price, 
                          String category, Integer stockQuantity) {
        this.id = id != null ? id.toString() : null;
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
        this.currency = "INR";
        this.imageUrl = getDefaultImageUrl(category);
        this.stockQuantity = stockQuantity != null ? stockQuantity : 0;
        this.stockState = calculateStockState(this.stockQuantity);
    }

    public ProductResponse(String id, String name, String description, BigDecimal price, 
                          String category, Integer stockQuantity, String stockState) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
        this.currency = "INR";
        this.imageUrl = getDefaultImageUrl(category);
        this.stockQuantity = stockQuantity != null ? stockQuantity : 0;
        this.stockState = stockState != null ? stockState : calculateStockState(this.stockQuantity);
    }

    /**
     * Calculate stock state based on quantity.
     * Matches execution layer StockState enum:
     * - OUT_OF_STOCK: quantity = 0
     * - LOW_STOCK: quantity > 0 and quantity <= 10
     * - IN_STOCK: quantity > 10
     */
    private String calculateStockState(Integer quantity) {
        if (quantity == null || quantity == 0) {
            return "OUT_OF_STOCK";
        }
        if (quantity <= 10) {
            return "LOW_STOCK";
        }
        return "IN_STOCK";
    }

    /**
     * Get default image URL based on category.
     * Maps to category-based image URLs for frontend display.
     */
    private String getDefaultImageUrl(String category) {
        return "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&q=80&w=800";
    }

    // Getters and Setters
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
        // Update stock state when quantity changes
        this.stockState = calculateStockState(stockQuantity);
    }

    public String getStockState() {
        return stockState;
    }

    public void setStockState(String stockState) {
        this.stockState = stockState;
    }

    @Override
    public String toString() {
        return "ProductResponse{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", price=" + price +
                ", category='" + category + '\'' +
                ", stockQuantity=" + stockQuantity +
                ", stockState='" + stockState + '\'' +
                '}';
    }
}
