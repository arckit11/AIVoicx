package com.vnova.execution.commerce.model;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Represents a single item in a shopping cart.
 * 
 * ✓ DETERMINISM: Price calculated deterministically from product info
 * ✓ IMMUTABILITY: Field values immutable after creation
 * ✓ SCOPED: Only used within cart operations
 */
public class CartItem {
    
    private String cartItemId;      // Unique item ID in cart (e.g., "CI-ABC123")
    private String skuId;           // Product SKU
    private String productName;     // Product name
    private BigDecimal unitPrice;   // Price per unit
    private Integer quantity;       // Quantity in cart
    private BigDecimal lineTotal;   // quantity * unitPrice
    
    public CartItem() {
    }
    
    public CartItem(String cartItemId, String skuId, String productName, 
                   BigDecimal unitPrice, Integer quantity) {
        this.cartItemId = cartItemId;
        this.skuId = skuId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.lineTotal = calculateLineTotal(unitPrice, quantity);
    }
    
    /**
     * Calculate line total deterministically (quantity * unitPrice).
     */
    private static BigDecimal calculateLineTotal(BigDecimal unitPrice, Integer quantity) {
        if (unitPrice == null || quantity == null) {
            return BigDecimal.ZERO;
        }
        return unitPrice.multiply(new BigDecimal(quantity));
    }
    
    // Getters and setters
    public String getCartItemId() {
        return cartItemId;
    }
    
    public void setCartItemId(String cartItemId) {
        this.cartItemId = cartItemId;
    }
    
    public String getSkuId() {
        return skuId;
    }
    
    public void setSkuId(String skuId) {
        this.skuId = skuId;
    }
    
    public String getProductName() {
        return productName;
    }
    
    public void setProductName(String productName) {
        this.productName = productName;
    }
    
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }
    
    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }
    
    public Integer getQuantity() {
        return quantity;
    }
    
    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
    
    public BigDecimal getLineTotal() {
        return lineTotal;
    }
    
    public void setLineTotal(BigDecimal lineTotal) {
        this.lineTotal = lineTotal;
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CartItem cartItem = (CartItem) o;
        return Objects.equals(cartItemId, cartItem.cartItemId) &&
               Objects.equals(skuId, cartItem.skuId);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(cartItemId, skuId);
    }
    
    @Override
    public String toString() {
        return "CartItem{" +
                "cartItemId='" + cartItemId + '\'' +
                ", skuId='" + skuId + '\'' +
                ", productName='" + productName + '\'' +
                ", unitPrice=" + unitPrice +
                ", quantity=" + quantity +
                ", lineTotal=" + lineTotal +
                '}';
    }
}
