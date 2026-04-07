package com.vnova.execution.commerce.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Internal representation of a shopping cart for a session.
 * 
 * ✓ SESSION SCOPED: One cart per sessionId
 * ✓ DETERMINISTIC: Cart state calculated from stored items
 * ✓ MUTABLE: Items can be added/removed
 * ✓ STAT TRACKING: Maintains total price, item count
 */
public class Cart {
    
    private String id;  // Cart ID (UUID or customerId-sessionId)
    private String customerId;
    private String sessionId;
    private LinkedHashMap<String, CartItem> items;  // Maintain insertion order
    private BigDecimal totalPrice;
    private Long createdAt;
    private Long lastModifiedAt;
    
    public Cart(String sessionId) {
        this.id = java.util.UUID.randomUUID().toString();
        this.sessionId = sessionId;
        this.items = new LinkedHashMap<>();
        this.totalPrice = BigDecimal.ZERO;
        this.createdAt = System.currentTimeMillis();
        this.lastModifiedAt = System.currentTimeMillis();
    }

    public Cart(String id, String customerId, String sessionId) {
        this.id = id;
        this.customerId = customerId;
        this.sessionId = sessionId;
        this.items = new LinkedHashMap<>();
        this.totalPrice = BigDecimal.ZERO;
        this.createdAt = System.currentTimeMillis();
        this.lastModifiedAt = System.currentTimeMillis();
    }
    
    /**
     * Add or update item in cart.
     * Returns true if item was added, false if updated.
     */
    public boolean addItem(CartItem item) {
        if (item == null || item.getSkuId() == null) {
            throw new IllegalArgumentException("CartItem and SKU ID must not be null");
        }
        
        String skuId = item.getSkuId();
        boolean isNewItem = !items.containsKey(skuId);
        
        if (isNewItem) {
            // New item
            items.put(skuId, item);
        } else {
            // Update existing item: increment quantity
            CartItem existing = items.get(skuId);
            int newQuantity = existing.getQuantity() + item.getQuantity();
            existing.setQuantity(newQuantity);
            existing.setLineTotal(existing.getUnitPrice().multiply(new BigDecimal(newQuantity)));
        }
        
        recalculateTotal();
        lastModifiedAt = System.currentTimeMillis();
        return isNewItem;
    }
    
    /**
     * Remove item from cart by SKU ID.
     * Returns true if item was removed, false if not found.
     */
    public boolean removeItem(String skuId) {
        if (items.containsKey(skuId)) {
            items.remove(skuId);
            recalculateTotal();
            lastModifiedAt = System.currentTimeMillis();
            return true;
        }
        return false;
    }
    
    /**
     * Get item by SKU ID.
     */
    public CartItem getItem(String skuId) {
        return items.get(skuId);
    }
    
    /**
     * Get all items in cart.
     */
    public List<CartItem> getItems() {
        return new ArrayList<>(items.values());
    }
    
    /**
     * Check if item exists in cart.
     */
    public boolean containsItem(String skuId) {
        return items.containsKey(skuId);
    }
    
    /**
     * Clear all items from cart.
     */
    public void clear() {
        items.clear();
        totalPrice = BigDecimal.ZERO;
        lastModifiedAt = System.currentTimeMillis();
    }
    
    /**
     * Recalculate total price from items (deterministic).
     */
    private void recalculateTotal() {
        totalPrice = items.values().stream()
            .map(CartItem::getLineTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    
    /**
     * Get total item count in cart.
     */
    public int getItemCount() {
        return items.size();
    }
    
    /**
     * Get total quantity of all items.
     */
    public int getTotalQuantity() {
        return items.values().stream()
            .mapToInt(CartItem::getQuantity)
            .sum();
    }
    
    // Getters
    public String getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }
    
    public String getSessionId() {
        return sessionId;
    }
    
    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public BigDecimal getTotal() {
        return totalPrice;
    }
    
    public Long getCreatedAt() {
        return createdAt;
    }
    
    public Long getLastModifiedAt() {
        return lastModifiedAt;
    }
    
    @Override
    public String toString() {
        return "Cart{" +
                "sessionId='" + sessionId + '\'' +
                ", itemCount=" + items.size() +
                ", totalQuantity=" + getTotalQuantity() +
                ", totalPrice=" + totalPrice +
                '}';
    }
}
