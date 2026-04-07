package com.vnova.execution.commerce.model;

/**
 * Request for cart operations.
 */
public class CartRequest {
    private String sessionId;
    private String skuId;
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
