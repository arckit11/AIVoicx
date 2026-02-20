package com.vnova.execution.cart;

import java.util.HashMap;
import java.util.Map;

/**
 * In-memory cart model.
 */
public class Cart {

    private final String sessionId;
    private final Map<String, Integer> items = new HashMap<>(); // productId → quantity

    public Cart(String sessionId) {
        this.sessionId = sessionId;
    }

    public void addItem(String productId, int quantity) {
        items.merge(productId, quantity, Integer::sum);
    }

    public boolean removeItem(String productId) {
        return items.remove(productId) != null;
    }

    public void clear() {
        items.clear();
    }

    public Map<String, Integer> getItems() {
        return Map.copyOf(items);
    }

    public int getTotalItems() {
        return items.values().stream().mapToInt(Integer::intValue).sum();
    }

    public String getSessionId() {
        return sessionId;
    }
}
