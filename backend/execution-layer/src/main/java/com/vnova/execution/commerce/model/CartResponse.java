package com.vnova.execution.commerce.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response containing cart information.
 */
public class CartResponse {
    @JsonProperty("session_id")
    private String sessionId;

    @JsonProperty("total_items")
    private Integer totalItems;

    @JsonProperty("items")
    private List<Map<String, Object>> items;

    @JsonProperty("message")
    private String message;

    private Cart cart;

    @JsonProperty("total")
    private BigDecimal total;

    public CartResponse() {
    }

    public CartResponse(String sessionId, Integer totalItems, List<Map<String, Object>> items) {
        this.sessionId = sessionId;
        this.totalItems = totalItems;
        this.items = items;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public Integer getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(Integer totalItems) {
        this.totalItems = totalItems;
    }

    public List<Map<String, Object>> getItems() {
        return items;
    }

    public void setItems(List<Map<String, Object>> items) {
        this.items = items;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Cart getCart() {
        return cart;
    }

    public void setCart(Cart cart) {
        this.cart = cart;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }
}
