package com.vnova.execution.commerce.fake;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.vnova.execution.commerce.model.Cart;
import com.vnova.execution.commerce.model.CartItem;
import com.vnova.execution.commerce.model.CartRequest;
import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.plugin.ProductExecutionGateway;
import com.vnova.execution.plugin.model.Product;

import reactor.core.publisher.Mono;

/**
 * Fake cart plugin providing deterministic cart management with session-based state.
 * 
 * ✓ SESSION SCOPED: Maintains separate cart per sessionId
 * ✓ STATE PERSISTENT: Items stay in cart between operations
 * ✓ PRODUCT VALIDATED: Verifies products exist before adding
 * ✓ DETERMINISM: Cart state always reflects actual operations
 * ✓ REPLACEABLE: Can be swapped with real implementation via config
 */
@Component("fakeCartPlugin")
@ConditionalOnProperty(name = "commerce.cart-mode", havingValue = "FAKE", matchIfMissing = true)
public class FakeCartPlugin implements CartPlugin {

    private final ProductExecutionGateway productGateway;
    
    // Session → Cart mapping (concurrent for thread safety)
    private final ConcurrentHashMap<String, Cart> sessionCarts;
    
    public FakeCartPlugin(ProductExecutionGateway productGateway) {
        this.productGateway = productGateway;
        this.sessionCarts = new ConcurrentHashMap<>();
    }

    @Override
    public Mono<Cart> createCart(String customerId) {
        String cartId = java.util.UUID.randomUUID().toString();
        Cart cart = new Cart(cartId, customerId, "session-" + customerId);
        sessionCarts.put(cartId, cart);
        return Mono.just(cart);
    }

    @Override
    public Mono<Cart> getCart(String cartId) {
        return Mono.justOrEmpty(sessionCarts.getOrDefault(cartId, null));
    }

    @Override
    public Mono<CartResponse> addToCart(CartRequest request) {
        if (request == null || request.getSkuId() == null) {
            return Mono.error(new IllegalArgumentException("CartRequest and SKU ID must not be null"));
        }

        String sessionId = request.getSessionId() != null ? request.getSessionId() : "default-session";
        if (sessionId.isBlank()) {
            return Mono.error(new IllegalArgumentException("Session ID must not be blank"));
        }
        String skuId = request.getSkuId();
        int quantity = request.getQuantity() != null ? request.getQuantity() : 1;
        
        if (quantity < 1) {
            return Mono.error(new IllegalArgumentException("Quantity must be at least 1"));
        }

        // Validate product exists
        return productGateway.getProductById(skuId)
            .map(product -> {
                Cart cart = sessionCarts.computeIfAbsent(sessionId, key -> new Cart(sessionId));

                CartItem cartItem = new CartItem(
                    generateCartItemId(sessionId, skuId),
                    skuId,
                    product.getName(),
                    product.getPrice(),
                    quantity
                );

                boolean isNewItem = cart.addItem(cartItem);

                CartResponse response = new CartResponse();
                response.setSessionId(sessionId);
                response.setTotalItems(cart.getItemCount());
                response.setItems(mapCartToResponse(cart));
                response.setTotal(cart.getTotal());
                response.setMessage(isNewItem
                    ? "Item " + product.getName() + " (qty " + quantity + ") added to cart"
                    : "Updated quantity for " + product.getName());
                return response;
            })
            .switchIfEmpty(Mono.fromSupplier(() -> {
                CartResponse response = new CartResponse();
                response.setSessionId(sessionId);
                response.setTotalItems(0);
                response.setTotal(java.math.BigDecimal.ZERO);
                response.setMessage("Product with SKU " + skuId + " not found");
                return response;
            }));
    }

    @Override
    public Mono<CartResponse> removeFromCart(CartRequest request) {
        if (request == null || request.getSkuId() == null) {
            return Mono.error(new IllegalArgumentException("CartRequest and SKU ID must not be null"));
        }

        String sessionId = request.getSessionId() != null ? request.getSessionId() : "default-session";
        String skuId = request.getSkuId();
        
        // Get cart for session
        Cart cart = sessionCarts.getOrDefault(sessionId, new Cart(sessionId));
        
        // Remove item
        boolean removed = cart.removeItem(skuId);
        
        // Clean up empty carts
        if (cart.getItemCount() == 0) {
            sessionCarts.remove(sessionId);
        } else {
            // Update cart in map
            sessionCarts.put(sessionId, cart);
        }
        
        // Build response
        CartResponse response = new CartResponse();
        response.setSessionId(sessionId);
        response.setTotalItems(cart.getItemCount());
        response.setItems(mapCartToResponse(cart));
        response.setTotal(cart.getTotal());
        response.setMessage(removed 
            ? "Item removed from cart"
            : "Item not found in cart");
        
        return Mono.just(response);
    }

    @Override
    public Mono<CartResponse> viewCart(String sessionId) {
        String resolvedSessionId = (sessionId == null || sessionId.isEmpty())
                ? "default-session"
                : sessionId;

        // Get or create empty cart
        Cart cart = sessionCarts.computeIfAbsent(resolvedSessionId, Cart::new);
        
        // Build response
        CartResponse response = new CartResponse();
        response.setSessionId(resolvedSessionId);
        response.setTotalItems(cart.getItemCount());
        response.setItems(mapCartToResponse(cart));
        response.setTotal(cart.getTotal());
        response.setMessage(cart.getItemCount() == 0 
            ? "Cart is empty"
            : "Cart contains " + cart.getTotalQuantity() + " item(s)");
        
        return Mono.just(response);
    }
    
    /**
     * Generate deterministic cart item ID from session and SKU.
     */
    private String generateCartItemId(String sessionId, String skuId) {
        // Use hash of sessionId + skuId combination for deterministic ID
        long hash = 5381;
        String combined = sessionId + ":" + skuId;
        for (int i = 0; i < combined.length(); i++) {
            hash = ((hash << 5) + hash) + combined.charAt(i);
        }
        return "CI-" + Math.abs(hash % 1000000);  // Last 6 digits, deterministic
    }
    
    /**
     * Convert Cart object to response item list.
     */
    private List<Map<String, Object>> mapCartToResponse(Cart cart) {
        return cart.getItems().stream()
            .map(item -> {
                Map<String, Object> itemMap = new LinkedHashMap<>();
                itemMap.put("cart_item_id", item.getCartItemId());
                itemMap.put("sku_id", item.getSkuId());
                itemMap.put("name", item.getProductName());
                itemMap.put("quantity", item.getQuantity());
                itemMap.put("unit_price", item.getUnitPrice());
                itemMap.put("line_total", item.getLineTotal());
                return itemMap;
            })
            .collect(Collectors.toList());
    }
}
