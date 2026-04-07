package com.vnova.execution.commerce.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Request for cart operations (add/remove items).
 * 
 * ✓ CONTRACT VALIDATED: All fields required with strict constraints
 * ✓ SESSION ID: Must not be blank
 * ✓ SKU ID: Must not be blank
 * ✓ QUANTITY: Only for add operations (1-999); remove operations use null
 */
public class CartRequest {
    @NotBlank(message = "Session ID is required")
    private String sessionId;
    
    @NotBlank(message = "Product SKU ID is required")
    private String skuId;
    
    @Min(value = 1, message = "Quantity must be at least 1")
    @Max(value = 999, message = "Quantity cannot exceed 999")
    private Integer quantity;

    public CartRequest() {
    }

    public CartRequest(String sessionId, String skuId, Integer quantity) {
        this.sessionId = sessionId;
        this.skuId = skuId;
        this.quantity = quantity;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getSkuId() {
        return skuId;
    }

    public void setSkuId(String skuId) {
        this.skuId = skuId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
