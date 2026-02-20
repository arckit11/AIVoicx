package com.vnova.execution.cart;

import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory cart repository — stores carts keyed by session ID.
 */
@Repository
public class CartRepository {

    private final Map<String, Cart> carts = new ConcurrentHashMap<>();

    public Cart getOrCreate(String sessionId) {
        return carts.computeIfAbsent(sessionId, Cart::new);
    }

    public void save(Cart cart) {
        carts.put(cart.getSessionId(), cart);
    }

    public void delete(String sessionId) {
        carts.remove(sessionId);
    }
}
